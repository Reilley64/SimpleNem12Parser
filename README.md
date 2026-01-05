# SimpleNem12Parser

## List of clarification questions
* Do we need to validate the existence and positions of the 100 and 900 records?
* Can the file be empty between the meter reads after the 100 record and before the 900 record? Should we return an empty list if it is?
* How strict should the parsing be? If we find a record type that doesn't match or a malformed date, should we throw an exception or just skip the record?
* If there is an empty line between the 100 and 900 records, should we skip it or throw an exception?
* Should we validate the NMI format and energy unit values?
* What is the maximum number of records expected in a file? What is the average number of records?
* Are there any performance requirements we should be considering when implementing this?

## Instruction on how to review
* I have created the implementation in the SimpleNem12ParserImpl as instructed
* I have created a unit test suite for the SimpleNem12ParserImpl class using JUnit in the SimpleNem12ParserTests class
* I have used Gradle to add the JUnit library as a dependency
