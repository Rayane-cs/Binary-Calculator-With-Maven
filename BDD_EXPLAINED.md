# BDD explained: addition
This guide follows one real example in this repository: `111011 + 101111 = 1101010`.

## 1. What BDD is
1. Describe a behaviour first in plain sentences that a person can understand.
2. Put those sentences in a structured feature file and connect them to automated steps.
3. Run the steps to check that the current program does what the behaviour says.
4. Write or change code until the checks pass, then improve the design without changing behaviour.
5. Your teacher asks for BDD so you can show that requirements guide the code and tests, not just describe the finished result.

## 2. The big picture
```mermaid
sequenceDiagram
    participant F as addition.feature
    participant R as BddTest
    participant S as AdditionSteps
    participant A as Alu
    participant C as RippleCarryAdder, FullAdder, Gate
    F->>R: Describe behaviour and provide an example row
    R->>S: Match Given, When, Then sentences
    S->>A: Alu.execute(a, b, "+", mode)
    A->>C: RippleCarryAdder.add(a, b, false)
    C-->>A: Return sum, carry, and trace from gates
    A-->>S: Return AluResult
    S->>S: Assert expected result and flags
    S-->>R: Pass is green; assertion failure is red
```
`BddTest` asks the JUnit Platform to run the Cucumber engine. Cucumber reads the feature, matches its sentences to methods in `AdditionSteps`, and the `When` method calls the production ALU. A `Then` assertion decides whether that example passes. Any failed assertion makes that example red. The test calls `calculator-core` directly and does not open the JavaFX window.

## 3. The Gherkin file, line by line
Source: [addition.feature](./calculator-bdd/src/test/resources/features/addition.feature), lines 1-16.
```gherkin
1  | Feature: Binary addition
2  |   As a student
3  |   I want to add two 16-bit binary values
4  |   So that I can see the result and the arithmetic flags
5  |
6  |   Scenario Outline: Add binary values in a selected mode
7  |     Given the calculator is in <mode> mode
8  |     And A is "<a>"
9  |     And B is "<b>"
10 |     When I compute "+"
11 |     Then the result is "<result>"
12 |     And the carry cell is <carry>
13 |     And flag C is <carry>
14 |     And flag V is <overflow>
15 |     And flag Z is <zero>
16 |     And flag N is <negative>
```
Source: [addition.feature](./calculator-bdd/src/test/resources/features/addition.feature), lines 18-24.
```gherkin
18 |     Examples:
19 |       | mode     | a                | b                | result           | carry | overflow | zero | negative |
20 |       | unsigned | 111011           | 101111           | 1101010          | 0     | 0        | 0    | 0        |
21 |       | unsigned | 01010            | 11101            | 100111           | 0     | 0        | 0    | 0        |
22 |       | unsigned |                  | 1                | 1                | 0     | 0        | 0    | 0        |
23 |       | unsigned | 1111111111111111 | 1                | 0                | 1     | 1        | 1    | 0        |
24 |       | signed   | 0111111111111111 | 1                | 1000000000000000 | 0     | 1        | 0    | 1        |
```
What the keywords mean:

- **Feature** names the behaviour: binary addition.
- The `As a student`, `I want`, and `So that` lines explain who needs it and why. They are readable context, not executable steps.
- **Scenario Outline** means the same steps will be run with different input values.
- This file has no **Background**. A Background would hold Given steps repeated before each scenario.
- **Given** sets up the mode and inputs. **And** adds another setup or expected condition.
- **When** is the action: ask the calculator to compute `"+"`.
- **Then** states what must be true. Here the result and five displayed carry/flag values are checked.
- **Examples** names a table. Its header names the placeholders and each following row creates one separate test run. This file therefore runs five examples.

For line 20, Cucumber replaces `<mode>` with `unsigned`, `<a>` with `111011`, `<b>` with `101111`, and `<result>` with `1101010`. It also replaces `<carry>`, `<overflow>`, `<zero>`, and `<negative>` with that row's values. The quote marks remain in the Gherkin sentence; `{string}` captures only the contents (`111011`) for the Java method. Line 22 deliberately supplies an empty A value.

## 4. The step definitions, line by line
Source: [AdditionSteps.java](./calculator-bdd/src/test/java/io/github/rayanecs/binarycalculator/bdd/steps/AdditionSteps.java), lines 15-24.
```java
15 | public class AdditionSteps {
16 |     private Mode mode;
17 |     private BitWord a;
18 |     private BitWord b;
19 |     private AluResult result;
20 |
21 |     @Given("the calculator is in {word} mode")
22 |     public void theCalculatorIsInMode(String modeName) {
23 |         mode = Mode.valueOf(modeName.toUpperCase(Locale.ROOT));
24 |     }
```
Source: [AdditionSteps.java](./calculator-bdd/src/test/java/io/github/rayanecs/binarycalculator/bdd/steps/AdditionSteps.java), lines 26-39.
```java
26 |     @Given("A is {string}")
27 |     public void aIs(String bits) {
28 |         a = BitWord.fromBinary(bits);
29 |     }
30 |
31 |     @Given("B is {string}")
32 |     public void bIs(String bits) {
33 |         b = BitWord.fromBinary(bits);
34 |     }
35 |
36 |     @When("I compute {string}")
37 |     public void iCompute(String operator) {
38 |         result = Alu.execute(a, b, operator, mode);
39 |     }
```
Source: [AdditionSteps.java](./calculator-bdd/src/test/java/io/github/rayanecs/binarycalculator/bdd/steps/AdditionSteps.java), lines 41-54.
```java
41 |     @Then("the result is {string}")
42 |     public void theResultIs(String expectedBits) {
43 |         assertEquals(expectedBits, result.result().toBinaryString());
44 |     }
45 |
46 |     @Then("the carry cell is {int}")
47 |     public void theCarryCellIs(int expectedCarry) {
48 |         assertEquals(expectedCarry == 1, result.carryCell());
49 |     }
50 |
51 |     @Then("flag C is {int}")
52 |     public void flagCarryIs(int expectedCarry) {
53 |         assertEquals(expectedCarry == 1, result.flags().carry());
54 |     }
```
Source: [AdditionSteps.java](./calculator-bdd/src/test/java/io/github/rayanecs/binarycalculator/bdd/steps/AdditionSteps.java), lines 56-70.
```java
56 |     @Then("flag V is {int}")
57 |     public void flagOverflowIs(int expectedOverflow) {
58 |         assertEquals(expectedOverflow == 1, result.flags().overflow());
59 |     }
60 |
61 |     @Then("flag Z is {int}")
62 |     public void flagZeroIs(int expectedZero) {
63 |         assertEquals(expectedZero == 1, result.flags().zero());
64 |     }
65 |
66 |     @Then("flag N is {int}")
67 |     public void flagNegativeIs(int expectedNegative) {
68 |         assertEquals(expectedNegative == 1, result.flags().negative());
69 |     }
70 | }
```
How matching and state work:

- `@Given`, `@When`, and `@Then` tell Cucumber which kind of Gherkin step a method handles.
- The text inside the annotation must match the feature sentence. Cucumber expressions such as `{string}`, `{word}`, and `{int}` capture values and pass them to the method.
- For example, `A is "<a>"` becomes `A is "111011"` for the first row. It matches `@Given("A is {string}")`, and the captured text becomes the `bits` parameter.
- `<mode>` is not quoted in the feature. `{word}` captures it as `modeName`, then line 23 converts it to the `Mode` enum.
- `a`, `b`, `mode`, and `result` are fields on `AdditionSteps`. They hold state while one scenario runs. This class uses no separate World or context object; Cucumber creates the step-definition instance for each scenario.
- `@When` calls `Alu.execute`. The `Then` methods compare the expected values with the returned `AluResult`.
- Line 43 is the main result assertion: expected bits first, then the actual binary result. `assertEquals` comes from JUnit Jupiter. If they differ, JUnit reports a failure for that row.

## 5. The runner and configuration
Source: [BddTest.java](./calculator-bdd/src/test/java/io/github/rayanecs/binarycalculator/bdd/BddTest.java), lines 11-17.
```java
11 | /** Runs the project's Cucumber scenarios on the JUnit Platform. */
12 | @Suite
13 | @IncludeEngines("cucumber")
14 | @SelectPackages("features")
15 | @ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "io.github.rayanecs.binarycalculator.bdd.steps")
16 | @ConfigurationParameter(key = PLUGIN_PROPERTY_NAME, value = "pretty, html:target/cucumber.html, json:target/cucumber.json")
17 | public class BddTest {
```
`@Suite` makes this a JUnit Platform suite. `@IncludeEngines("cucumber")` selects the Cucumber engine, and `@SelectPackages("features")` selects the classpath `features` location. The glue setting points Cucumber to the Java package where `AdditionSteps` lives. The plugin setting prints readable progress and writes HTML and JSON reports under `target/`.

Source: [calculator-bdd/pom.xml](./calculator-bdd/pom.xml), lines 24-43.
```xml
24 |         <dependency>
25 |             <groupId>io.cucumber</groupId>
26 |             <artifactId>cucumber-java</artifactId>
27 |             <scope>test</scope>
28 |         </dependency>
29 |         <dependency>
30 |             <groupId>io.cucumber</groupId>
31 |             <artifactId>cucumber-junit-platform-engine</artifactId>
32 |             <scope>test</scope>
33 |         </dependency>
34 |         <dependency>
35 |             <groupId>org.junit.platform</groupId>
36 |             <artifactId>junit-platform-suite</artifactId>
37 |             <scope>test</scope>
38 |         </dependency>
39 |         <dependency>
40 |             <groupId>org.junit.jupiter</groupId>
41 |             <artifactId>junit-jupiter</artifactId>
42 |             <scope>test</scope>
43 |         </dependency>
```
The BDD module gets `cucumber-java` for the step annotations, the Cucumber JUnit Platform engine to discover Gherkin scenarios, the JUnit suite API for `BddTest`, and JUnit Jupiter for assertions. The test-scoped `calculator-ui` dependency brings in the project modules needed by the tests; the addition step itself calls the core ALU.

Source: [pom.xml](./pom.xml), lines 25-26.
```xml
25 |         <cucumber.version>7.33.0</cucumber.version>
26 |         <junit.version>5.14.2</junit.version>
```
Source: [pom.xml](./pom.xml), lines 50-63.
```xml
50 |             <dependency>
51 |                 <groupId>io.cucumber</groupId>
52 |                 <artifactId>cucumber-bom</artifactId>
53 |                 <version>${cucumber.version}</version>
54 |                 <type>pom</type>
55 |                 <scope>import</scope>
56 |             </dependency>
57 |             <dependency>
58 |                 <groupId>org.junit</groupId>
59 |                 <artifactId>junit-bom</artifactId>
60 |                 <version>${junit.version}</version>
61 |                 <type>pom</type>
62 |                 <scope>import</scope>
63 |             </dependency>
```
Source: [pom.xml](./pom.xml), lines 88-92.
```xml
88 |                 <plugin>
89 |                     <groupId>org.apache.maven.plugins</groupId>
90 |                     <artifactId>maven-surefire-plugin</artifactId>
91 |                     <version>${maven-surefire-plugin.version}</version>
92 |                 </plugin>
```
The parent Maven POM pins Cucumber 7.33.0 and JUnit 5.14.2 in properties, imports their BOMs for dependency versions, and manages Surefire 3.6.1. When you run `mvnw.cmd test`, Maven reaches the test phase, Surefire runs the JUnit Platform suite, and the Cucumber engine executes the features. The `-am` option in the hands-on command also builds required modules.

## 6. From the step to the real code
For the first example row, the step method has parsed A and B as 16-bit `BitWord` values. Empty or shorter inputs are padded with zeros by `BitWord.fromBinary`; the adder reads each word from least significant bit to most significant bit.

Source: [Alu.java](./calculator-core/src/main/java/io/github/rayanecs/binarycalculator/core/alu/Alu.java), lines 39-49.
```java
39 |         boolean subtraction = "-".equals(operator);
40 |         if (!subtraction && !"+".equals(operator)) {
41 |             throw new IllegalArgumentException(
42 |                     "Only addition (+), subtraction (-), multiplication (*), division (/), and modulo (%) are supported.");
43 |         }
44 |
45 |         RippleCarryAdder.Result result = subtraction
46 |                 ? RippleCarryAdder.subtract(a, b)
47 |                 : RippleCarryAdder.add(a, b, false);
48 |         return new AluResult(result.word(), result.carryOut(), flagsFor(result, mode, subtraction), result.trace());
49 |     }
```
For `"+"`, line 47 chooses `RippleCarryAdder.add` and sets the initial carry to `false` (zero). The result includes the word, final carry, flags, and trace.

For `"+"`, `RippleCarryAdder.add(a, b, false)` sets up narration and input events, then delegates to `addTraced`. That method iterates through all 16 bit positions; the carry leaving one position becomes the carry entering the next.

Source: [RippleCarryAdder.java](./calculator-core/src/main/java/io/github/rayanecs/binarycalculator/core/gate/RippleCarryAdder.java), lines 85-106.
```java
85 |         for (int position = 0; position < BitWord.WIDTH; position++) {
86 |             if (position == BitWord.WIDTH - 1) {
87 |                 carryIntoMostSignificantBit = carry;
88 |             }
89 |             boolean aBit = a.bitAt(position);
90 |             boolean bBit = b.bitAt(position);
91 |             boolean carryInBit = carry;
92 |             AdderResult cell = FullAdder.addTraced(
93 |                     aBit,
94 |                     bBit,
95 |                     carryInBit,
96 |                     "fa[" + position + "]",
97 |                     "a[" + position + "]",
98 |                     bWirePrefix + "[" + position + "]",
99 |                     "carry[" + position + "]",
100 |                     "sum[" + position + "]",
101 |                     "carry[" + (position + 1) + "]",
102 |                     parallelGateTick,
103 |                     tickOffset + position + 1,
104 |                     events);
105 |             sumBits[position] = cell.sum();
106 |             carry = cell.carry();
```
The `position` loop is an index, not arithmetic on an operand value. Each call to `FullAdder.addTraced` works on Boolean signals for one bit.

Source: [FullAdder.java](./calculator-core/src/main/java/io/github/rayanecs/binarycalculator/core/gate/FullAdder.java), lines 36-45.
```java
36 |         AdderResult first = HalfAdder.addTraced(
37 |                 a,
38 |                 b,
39 |                 prefix + ".propagate",
40 |                 aWireId,
41 |                 bWireId,
42 |                 propagateWireId,
43 |                 generateWireId,
44 |                 parallelGateTick,
45 |                 events);
```
Source: [FullAdder.java](./calculator-core/src/main/java/io/github/rayanecs/binarycalculator/core/gate/FullAdder.java), lines 46-64.
```java
46 |         AdderResult second = HalfAdder.addTraced(
47 |                 first.sum(),
48 |                 carryIn,
49 |                 prefix + ".sum",
50 |                 propagateWireId,
51 |                 carryInWireId,
52 |                 sumWireId,
53 |                 carryTermWireId,
54 |                 tick,
55 |                 events);
56 |         TraceEvent carryOut = Gate.OR.evaluateAndTrace(
57 |                 prefix + ".carry-or",
58 |                 List.of(generateWireId, carryTermWireId),
59 |                 carryOutWireId,
60 |                 tick,
61 |                 first.carry(),
62 |                 second.carry());
63 |         events.add(carryOut);
64 |         return new AdderResult(second.sum(), carryOut.value());
```
The full adder combines two half adders. The first finds the bit-pair's propagate and generate signals; the second adds the carry-in. The OR gate combines the two carry terms.

Source: [HalfAdder.java](./calculator-core/src/main/java/io/github/rayanecs/binarycalculator/core/gate/HalfAdder.java), lines 28-34.
```java
28 |         TraceEvent sum = Gate.XOR.evaluateAndTrace(
29 |                 idPrefix + ".xor", List.of(aWireId, bWireId), sumWireId, tick, a, b);
30 |         TraceEvent carry = Gate.AND.evaluateAndTrace(
31 |                 idPrefix + ".and", List.of(aWireId, bWireId), carryWireId, tick, a, b);
32 |         events.add(sum);
33 |         events.add(carry);
34 |         return new AdderResult(sum.value(), carry.value());
```
XOR gives a half-adder's sum bit; AND gives its carry. The full adder's carry logic is `(A AND B) OR ((A XOR B) AND carryIn)`. Those are gate operations, not Java arithmetic on the input values.

Source: [Gate.java](./calculator-core/src/main/java/io/github/rayanecs/binarycalculator/core/gate/Gate.java), lines 33-38.
```java
33 |         return switch (this) {
34 |             case AND -> inputs[0] && inputs[1];
35 |             case OR -> inputs[0] || inputs[1];
36 |             case XOR -> inputs[0] ^ inputs[1];
37 |             case NOT -> !inputs[0];
38 |         };
```
For the example `111011 + 101111`, the words are stored least-significant bit first internally. This table follows that processing order:

| Bit position | A bit | B bit | Carry in | Sum bit | Carry out |
| ---: | ---: | ---: | ---: | ---: | ---: |
| 0 (rightmost) | 1 | 1 | 0 | 0 | 1 |
| 1 | 1 | 1 | 1 | 1 | 1 |
| 2 | 0 | 1 | 1 | 0 | 1 |

Reading the final sum from the most significant side gives `1101010`. The loop and bit positions use Java control flow, but `calculator-core` must not use Java's `+` operator to add the operand values. The actual sum and carry are built from `XOR`, `AND`, and `OR` gate primitives.

## 7. Red, Green, Refactor in this project
1. **Red:** write a scenario that describes the expected addition result and flags. Run it and check that incorrect or missing behaviour fails.
2. **Green:** implement the smallest gate-level addition that makes the scenario pass.
3. **Refactor:** improve structure while keeping the scenario green.

Run `git log --oneline` from the repository root to see the history. It prints newest commits first, so read the entries below from bottom to top to see the addition cycle:
```text
cd3386c test: add binary addition scenarios and oracle
e35fa91 feat: implement gate-level 16-bit addition
d4fca8f refactor: isolate addition flag construction
```
These are real commits in this repository. The test commit adds the addition scenarios, the feature commit implements the gate-level adder, and the refactor commit separates flag construction. The later trace-focused commits show another test/feature/refactor cycle around addition traces.

## 8. Try it yourself
From the repository root, this Windows command runs the addition outline through the JUnit runner and skips other Cucumber scenarios:
```bat
mvnw.cmd -pl calculator-bdd -am "-Dtest=BddTest" "-Dsurefire.failIfNoSpecifiedTests=false" "-Dcucumber.filter.name=Add binary values in a selected mode" test
```
The filter name is the real `Scenario Outline` title. `-Dtest=BddTest` avoids running the separate randomized oracle test. `-am` also builds required modules. The build summary can mention skipped scenarios because the filter excludes them; look for five addition examples, zero failures, and `BUILD SUCCESS`.

Now try a controlled failure:

1. Open [addition.feature](./calculator-bdd/src/test/resources/features/addition.feature).
2. In the first Examples row, change the expected result from `1101010` to `1101011`.
3. Run the command above again.
4. Read the red failure: the expected value is `1101011`, but the actual result is `1101010`. The mismatch points to the `Then the result is` assertion.
5. Change the expected value back to `1101010` and rerun. The five addition examples should pass.

You can add one more example row to the table:
```gherkin
| unsigned | 1 | 1 | 10 | 0 | 0 | 0 | 0 |
```
This checks `1 + 1 = 10`. There is no 16-bit carry-out, overflow, zero result, or negative sign, so the four flag/carry columns are all zero. The outline should now run six addition examples.

## 9. Cheat sheet
| BDD idea | Exact file in this repository |
| --- | --- |
| Human-readable addition behaviour and examples | [addition.feature](./calculator-bdd/src/test/resources/features/addition.feature) |
| Sentences connected to Java methods | [AdditionSteps.java](./calculator-bdd/src/test/java/io/github/rayanecs/binarycalculator/bdd/steps/AdditionSteps.java) |
| JUnit Platform Cucumber suite | [BddTest.java](./calculator-bdd/src/test/java/io/github/rayanecs/binarycalculator/bdd/BddTest.java) |
| Cucumber and JUnit test dependencies | [calculator-bdd/pom.xml](./calculator-bdd/pom.xml) |
| Shared version and Surefire management | [pom.xml](./pom.xml) |
| Operation selection and flags | [Alu.java](./calculator-core/src/main/java/io/github/rayanecs/binarycalculator/core/alu/Alu.java) |
| Bit-by-bit carry chain | [RippleCarryAdder.java](./calculator-core/src/main/java/io/github/rayanecs/binarycalculator/core/gate/RippleCarryAdder.java) |
| Sum and carry-in logic | [FullAdder.java](./calculator-core/src/main/java/io/github/rayanecs/binarycalculator/core/gate/FullAdder.java) |
| XOR/AND half-adder logic | [HalfAdder.java](./calculator-core/src/main/java/io/github/rayanecs/binarycalculator/core/gate/HalfAdder.java) |
| Boolean gate primitives | [Gate.java](./calculator-core/src/main/java/io/github/rayanecs/binarycalculator/core/gate/Gate.java) |

Questions a teacher could ask:

1. **What does BDD stand for?** Behaviour-Driven Development.
2. **What does the feature file describe?** The expected addition result and flags in plain Gherkin.
3. **What is a Scenario Outline?** One scenario template that runs once for each Examples row.
4. **What does `Given` do here?** It sets the mode and the two input words.
5. **How does Cucumber find a step method?** It matches the step text to a Cucumber annotation.
6. **Where does the real addition happen?** `Alu.execute` routes `+` to `RippleCarryAdder.add`.
7. **How is a full-adder sum bit made?** The half-adder uses XOR; carry uses AND and OR gates.
8. **Why check the expected result in a `Then` step?** It makes the described behaviour an automated pass/fail check.
