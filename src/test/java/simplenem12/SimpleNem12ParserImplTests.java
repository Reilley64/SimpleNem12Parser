package simplenem12;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.File;
import java.math.BigDecimal;
import java.net.URL;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

public class SimpleNem12ParserImplTests {
    private final SimpleNem12ParserImpl sut = new SimpleNem12ParserImpl();

    @ParameterizedTest
    @CsvSource({
            "6123456789, -36.84",
            "6987654321, 14.33"
    })
    public void ParseSimpleNem12_ShouldReturnExpectedTotalVolume(String nmi, BigDecimal expectedTotal) {
        // Arrange
        URL resource = getClass().getClassLoader().getResource("SimpleNem12.csv");
        assertNotNull(resource, "Test CSV should be in the classpath");

        File simpleNem12File = new File(resource.getFile());

        // Act
        Collection<MeterRead> meterReads = sut.parseSimpleNem12(simpleNem12File);

        // Assert
        MeterRead meterRead = meterReads.stream().filter(mr -> mr.getNmi().equals(nmi)).findFirst().orElse(null);
        assertNotNull(meterRead, "Meter read for NMI should not be null");

        assertEquals(expectedTotal, meterRead.getTotalVolume(), "Total volume should match expected value");
    }

    @Test
    public void ParseSimpleNem12_Without900RecordType_ShouldThrowIllegalArgumentException() {
        // Arrange
        URL resource = getClass().getClassLoader().getResource("SimpleNem12Without900RecordType.csv");
        assertNotNull(resource, "Test CSV should be in the classpath");

        File simpleNem12File = new File(resource.getFile());

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> sut.parseSimpleNem12(simpleNem12File));
        assertEquals("RecordType 900 must be the last line in the file", exception.getMessage(), "Exception message should match expected value");
    }

    @Test
    public void ParseSimpleNem12Line_WithEndSeenTrue_ThrowsIllegalArgumentException() {
        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> sut.parseSimpleNem12Line("900", new ArrayList<>(), new AtomicBoolean(true), new AtomicBoolean(true)));
        assertEquals("Line found after RecordType 900", exception.getMessage(), "Exception message should match expected value");
    }

    @Test
    public void ParseSimpleNem12Line_WithStartSeenFalseAndNon100RecordType_ThrowsIllegalStartException() {
        // Arrange
        String line = "200,6123456789,KWH";
        List<MeterRead> meterReads = new ArrayList<>();

        // Act & Assert
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> sut.parseSimpleNem12Line(line, meterReads, new AtomicBoolean(false), new AtomicBoolean(false)));
        assertEquals("RecordType 100 must be the first line in the file", exception.getMessage(), "Exception message should match expected value");
    }

    @Test
    public void ParseSimpleNem12Line_WithStartSeenFalseAnd100RecordType_SetsStartSeenTrue() {
        // Arrange
        String line = "100";
        List<MeterRead> meterReads = new ArrayList<>();
        AtomicBoolean startSeen = new AtomicBoolean(false);

        // Act
        sut.parseSimpleNem12Line(line, meterReads, startSeen, new AtomicBoolean(false));

        // Assert
        assertTrue(startSeen.get(), "StartSeen should be set to true after processing RecordType 100");
    }

    @Test
    public void ParseSimpleNem12Line_WithEmptyLine_IsSkipped() {
        // Arrange
        String line = " ";
        List<MeterRead> meterReads = new ArrayList<>();

        // Act
        sut.parseSimpleNem12Line(line, meterReads, new AtomicBoolean(true), new AtomicBoolean(false));

        // Assert
        assertEquals(0, meterReads.size(), "Empty line should not add a meter read");
    }

    @Test
    public void ParseSimpleNem12Line_WithInvalid200Record_ThrowsIllegalArgumentException() {
        // Arrange
        String line = "200,6123456789";
        List<MeterRead> meterReads = new ArrayList<>();

        // Act & Arrange
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> sut.parseSimpleNem12Line(line, meterReads, new AtomicBoolean(true), new AtomicBoolean(false)));
        assertEquals("Invalid 200 record: " + line, exception.getMessage(), "Exception message should match expected value");
    }

    @Test
    public void ParseSimpleNem12Line_WithInvalidNMI_ThrowsIllegalArgumentException() {
        // Arrange
        String nmi = "612345678";
        String line = String.format("200,%s,KWH", nmi);
        List<MeterRead> meterReads = new ArrayList<>();

        // Act & Arrange
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> sut.parseSimpleNem12Line(line, meterReads, new AtomicBoolean(true), new AtomicBoolean(false)));
        assertEquals("Invalid NMI format: " + nmi, exception.getMessage(), "Exception message should match expected value");
    }

    @Test
    public void ParseSimpleNem12Line_With300RecordBefore200Record_ThrowsInvalidArgumentException() {
        // Arrange
        String line = "300,20161113,-50.8,A";
        List<MeterRead> meterReads = new ArrayList<>();

        // Act & Arrange
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> sut.parseSimpleNem12Line(line, meterReads, new AtomicBoolean(true), new AtomicBoolean(false)));
        assertEquals("300 record without previous 200 record", exception.getMessage(), "Exception message should match expected value");
    }

    @Test
    public void ParseSimpleNem12Line_WithInvalid300Record_ThrowsIllegalArgumentException() {
        // Arrange
        String line = "300,20161113,-50.8";
        List<MeterRead> meterReads = new ArrayList<>(Collections.singletonList(new MeterRead("612345678", EnergyUnit.KWH)));

        // Act & Arrange
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> sut.parseSimpleNem12Line(line, meterReads, new AtomicBoolean(true), new AtomicBoolean(false)));
        assertEquals("Invalid 300 record: " + line, exception.getMessage(), "Exception message should match expected value");
    }

    @Test
    public void ParseSimpleNem12Line_With100RecordAfterOtherRecords_ThrowsIllegalArgumentException() {
        // Arrange
        String line = "100";
        List<MeterRead> meterReads = new ArrayList<>(Collections.singletonList(new MeterRead("612345678", EnergyUnit.KWH)));

        // Act & Arrange
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> sut.parseSimpleNem12Line(line, meterReads, new AtomicBoolean(true), new AtomicBoolean(false)));
        assertEquals("RecordType 100 found after the first line", exception.getMessage(), "Exception message should match expected value");
    }

    @Test
    public void ParseSimpleNem12Line_With900Record_SetsEndSeenTrue() {
        // Arrange
        String line = "900";
        List<MeterRead> meterReads = new ArrayList<>();
        AtomicBoolean endSeen = new AtomicBoolean(false);

        // Act
        sut.parseSimpleNem12Line(line, meterReads, new AtomicBoolean(true), endSeen);

        // Assert
        assertTrue(endSeen.get(), "End seen should be true after parsing 900 record");
    }

    @Test
    public void ParseSimpleNem12Line_WithUnknownRecordType_ThrowsIllegalArgumentException() {
        // Arrange
        String line = "400";
        List<MeterRead> meterReads = new ArrayList<>();

        // Act & Arrange
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> sut.parseSimpleNem12Line(line, meterReads, new AtomicBoolean(true), new AtomicBoolean(false)));
        assertEquals("Unknown record type: 400", exception.getMessage(), "Exception message should match expected value");
    }
}
