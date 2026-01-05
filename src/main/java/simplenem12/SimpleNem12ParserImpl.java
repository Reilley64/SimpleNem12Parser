package simplenem12;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

public class SimpleNem12ParserImpl implements SimpleNem12Parser {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Override
    public Collection<MeterRead> parseSimpleNem12(File simpleNem12File) {
        try (Stream<String> lines = Files.lines(simpleNem12File.toPath(), StandardCharsets.UTF_8)) {
            AtomicBoolean startSeen = new AtomicBoolean(false);
            AtomicBoolean endSeen = new AtomicBoolean(false);
            Collection<MeterRead> meterReads = lines.collect(
                    ArrayList::new,
                    (list, line) -> parseSimpleNem12Line(line, list, startSeen, endSeen),
                    ArrayList::addAll);
            if (!endSeen.get()) {
                throw new IllegalArgumentException("RecordType 900 must be the last line in the file");
            }
            return meterReads;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Parses a line in a Simple NEM12 file.
     *
     * @param line line from the Simple NEM12 file to parse.
     * @param meterReads the list of meter reads to add the parsed data to.
     * @param startSeen flag indicating if the start record has been seen
     * @param endSeen flag indicating if the end record has been seen
     */
    public void parseSimpleNem12Line(String line, List<MeterRead> meterReads, AtomicBoolean startSeen, AtomicBoolean endSeen) {
        if (endSeen.get()) {
            throw new IllegalArgumentException("Line found after RecordType 900");
        }

        String trimmedLine = line.trim();
        if (trimmedLine.isEmpty()) {
            return;
        }

        String[] parts = trimmedLine.split(",");
        int recordType = Integer.parseInt(parts[0]);

        if (!startSeen.get()) {
            if (recordType != 100) {
                throw new IllegalArgumentException("RecordType 100 must be the first line in the file");
            }

            startSeen.set(true);
            return;
        }

        switch (recordType) {
            case 200:
                if (parts.length < 3) {
                    throw new IllegalArgumentException("Invalid 200 record: " + line);
                }

                String nmi = parts[1];
                if (nmi.length() != 10) {
                    throw new IllegalArgumentException("Invalid NMI format: " + nmi);
                }

                EnergyUnit energyUnit = EnergyUnit.valueOf(parts[2]);

                meterReads.add(new MeterRead(nmi, energyUnit));

                return;

            case 300:
                if (meterReads.isEmpty()) {
                    throw new IllegalArgumentException("300 record without previous 200 record");
                }

                if (parts.length < 4) {
                    throw new IllegalArgumentException("Invalid 300 record: " + line);
                }

                LocalDate localDate = LocalDate.parse(parts[1], DATE_FORMATTER);
                BigDecimal volume = new BigDecimal(parts[2]);
                Quality quality = Quality.valueOf(parts[3]);
                MeterVolume meterVolume = new MeterVolume(volume, quality);

                meterReads.get(meterReads.size() - 1).appendVolume(localDate, meterVolume);

                return;

            case 100:
                throw new IllegalArgumentException("RecordType 100 found after the first line");

            case 900:
                endSeen.set(true);
                return;

            default:
                throw new IllegalArgumentException("Unknown record type: " + recordType);
        }
    }
}
