package onion.compiler.tools;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import onion.tools.ShellOutcome;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeFalse;

public class RunSamplesSpec extends ShellTest {
    @Rule public TemporaryFolder scratch = new TemporaryFolder();

    private ShellOutcome runSample(String path, String... args) throws IOException {
        return run(Files.readString(Path.of(path)), path, args);
    }

    // For programs that open their own reader over System.in. onion.IO caches its reader.
    private ShellOutcome runSampleWithStdin(String path, String input) throws IOException {
        var original = System.in;
        try {
            System.setIn(new ByteArrayInputStream(input.getBytes(UTF_8)));
            return runSample(path);
        } finally {
            System.setIn(original);
        }
    }

    private String capture(String path, String input) throws IOException {
        var original = System.out;
        var bytes = new ByteArrayOutputStream();
        try (var stream = new PrintStream(bytes, true, UTF_8)) {
            System.setOut(stream);
            assertSuccess(null, runSampleWithStdin(path, input));
            return bytes.toString(UTF_8);
        } finally {
            System.setOut(original);
        }
    }

    // runs ValVarInference.on
    @Test public void runsValVarInference() throws IOException {
        assertSuccess(60, runSample("run/ValVarInference.on"));
    }

    // runs FunctionTypesSample.on
    @Test public void runsFunctionTypesSample() throws IOException {
        assertSuccess(12, runSample("run/FunctionTypesSample.on"));
    }

    // runs PairSample.on
    @Test public void runsPairSample() throws IOException {
        assertSuccess("x", runSample("run/PairSample.on"));
    }

    // runs JavaCollectionsSample.on
    @Test public void runsJavaCollectionsSample() throws IOException {
        assertSuccess("a", runSample("run/JavaCollectionsSample.on"));
    }

    // runs PrimitivePrint.on
    @Test public void runsPrimitivePrint() throws IOException {
        assertSuccess(0, runSample("run/PrimitivePrint.on"));
    }

    // runs RecordLaws.on
    @Test public void runsRecordLaws() throws IOException {
        assertSuccess("ok", runSample("run/RecordLaws.on"));
    }

    // runs ToolDemo.on: contract, plan (no effects), then execution
    @Test public void runsToolDemo() throws IOException {
        var dir = scratch.newFolder().toPath();
        var src = dir.resolve("access.log"); var out = dir.resolve("report.txt");
        Files.writeString(src, "10.0.0.1 GET /index 200\nbroken\n10.0.0.2 GET /about 404\n");
        assertSuccess(0, runSample("run/ToolDemo.on", "--contract"));
        // --plan binds the real arguments and performs nothing.
        assertSuccess(0, runSample("run/ToolDemo.on", src.toString(), out.toString(), "--plan"));
        assertFalse("--plan wrote the report", Files.exists(out));
        // The real run writes it.
        assertSuccess(0, runSample("run/ToolDemo.on", src.toString(), out.toString(), "--top", "1"));
        var report = Files.readString(out);
        assertTrue(report, report.contains("lines read:    2"));
        assertTrue(report, report.contains("lines skipped: 1"));
        assertTrue(report, report.contains("line 2"));
    }

    // runs ConfigEditDemo.on: the edit changes exactly one line
    @Test public void runsConfigEditDemo() throws IOException {
        var dir = scratch.newFolder().toPath();
        var conf = dir.resolve("app.conf");
        var original = "# app config \u2014 do not commit secrets\nhost = prod.example.com\n\n" + "# port history: 8080 until 2025\nport   =   8080\ndebug = false\nowner = kota\n";
        Files.writeString(conf, original);
        // Plan first: nothing changes.
        assertSuccess(0, runSample("run/ConfigEditDemo.on", conf.toString(), "9090", "--plan"));
        assertEquals("--plan modified the file", original, Files.readString(conf));
        // The edit changes exactly the port line; every other byte survives.
        assertSuccess(0, runSample("run/ConfigEditDemo.on", conf.toString(), "9090"));
        var edited = Files.readString(conf);
        assertEquals(original.replace("port   =   8080", "port   =   9090"), edited);
    }

    // runs FixedWidthDemo.on
    @Test public void runsFixedWidthDemo() throws IOException {
        // A user-written Shape: prints the padded record, then eachLine splits
        // 2 good rows from 1 bad one. Compiling at all proves the L1 example held.
        assertTrue(runSample("run/FixedWidthDemo.on").succeeded());
    }

    // runs BrokenLogDemo.on
    @Test public void runsBrokenLogDemo() throws IOException {
        // Returns the number of lines it refused to pretend it had read: a thousand-line
        // log with every 200th line truncated.
        assertSuccess(5, runSample("run/BrokenLogDemo.on"));
    }

    // runs Primes.on
    @Test public void runsPrimes() throws IOException {
        assertSuccess(null, runSample("run/Primes.on"));
    }

    // runs LogSummary.on
    @Test public void runsLogSummary() throws IOException {
        assertSuccess(null, runSample("run/LogSummary.on"));
    }

    // runs DeptReport.on
    @Test public void runsDeptReport() throws IOException {
        assertSuccess(null, runSample("run/DeptReport.on"));
    }

    // runs WordStats.on
    @Test public void runsWordStats() throws IOException {
        assertSuccess(null, runSample("run/WordStats.on"));
    }

    // runs AdtExpr.on
    @Test public void runsAdtExpr() throws IOException {
        assertSuccess(null, runSample("run/AdtExpr.on"));
    }

    // runs ArchiveDemo.on
    @Test public void runsArchiveDemo() throws IOException {
        assertSuccess(null, runSample("run/ArchiveDemo.on"));
    }

    // runs OnionMathDemo.on
    @Test public void runsOnionMathDemo() throws IOException {
        assertSuccess(0, runSample("run/OnionMathDemo.on"));
    }

    // runs HashDemo.on
    @Test public void runsHashDemo() throws IOException {
        assertSuccess(0, runSample("run/HashDemo.on"));
    }

    // runs DateTimeDemo.on
    @Test public void runsDateTimeDemo() throws IOException {
        assertSuccess(0, runSample("run/DateTimeDemo.on"));
    }

    // runs ScalarsDemo.on
    @Test public void runsScalarsDemo() throws IOException {
        assertSuccess(0, runSample("run/ScalarsDemo.on"));
    }

    // runs CodecDemo.on
    @Test public void runsCodecDemo() throws IOException {
        assertSuccess(0, runSample("run/CodecDemo.on"));
    }

    // runs TextDemo.on
    @Test public void runsTextDemo() throws IOException {
        assertSuccess(0, runSample("run/TextDemo.on"));
    }

    // runs FormatDemo.on
    @Test public void runsFormatDemo() throws IOException {
        assertSuccess(0, runSample("run/FormatDemo.on"));
    }

    // runs SetOperations.on
    @Test public void runsSetOperations() throws IOException {
        assertSuccess("union=[apple, banana, cherry, date] intersection=[banana, cherry] diff=[apple]", runSample("run/SetOperations.on"));
    }

    // runs PrimitivePredicate.on
    @Test public void runsPrimitivePredicate() throws IOException {
        assertSuccess("[1, 3, 5]", runSample("run/PrimitivePredicate.on"));
    }

    // runs PrimitiveFunctionalInterfaces.on
    @Test public void runsPrimitiveFunctionalInterfaces() throws IOException {
        assertSuccess("[isPositive(5) = true, answer.get() = 42, doubleIt(21) = 42]", runSample("run/PrimitiveFunctionalInterfaces.on"));
    }

    // runs SortWithPrimitiveComparator.on
    @Test public void runsSortWithPrimitiveComparator() throws IOException {
        assertSuccess("[10, 20, 30] [10, 20, 30]", runSample("run/SortWithPrimitiveComparator.on"));
    }

    // runs CollectionUtilities.on
    @Test public void runsCollectionUtilities() throws IOException {
        assertSuccess("[Bob, Alice, Charlie]", runSample("run/CollectionUtilities.on"));
    }

    // runs Bidirectional.on
    @Test public void runsBidirectional() throws IOException {
        assertSuccess(null, runSample("run/Bidirectional.on"));
    }

    // runs CsvProcessor.on
    @Test public void runsCsvProcessor() throws IOException {
        assertSuccess("Processed 4 rows, average score = 87", runSample("run/CsvProcessor.on"));
    }

    // runs DataClass.on
    @Test public void runsDataClass() throws IOException {
        assertSuccess(null, runSample("run/DataClass.on"));
    }

    // runs Fibonacci.on
    @Test public void runsFibonacci() throws IOException {
        assertSuccess(null, runSample("run/Fibonacci.on"));
    }

    // runs FizzBuzz.on
    @Test public void runsFizzBuzz() throws IOException {
        assertSuccess(null, runSample("run/FizzBuzz.on"));
    }

    // runs CliArgsDemo.on
    @Test public void runsCliArgsDemo() throws IOException {
        assertSuccess("output=out.txt, paths=[a.txt, b.txt], verbose=true", runSample("run/CliArgsDemo.on", "--verbose", "--output=out.txt", "a.txt", "b.txt"));
    }

    // runs FileWordCounter.on
    @Test public void runsFileWordCounter() throws IOException {
        var dir = scratch.newFolder().toPath();
        var f = dir.resolve("words.txt");
        Files.writeString(f, "hello world\nfoo bar baz\n\ngood day\n");
        assertSuccess("Total words: 7", runSample("run/FileWordCounter.on", f.toString()));
    }

    // runs Factorial.on
    @Test public void runsFactorial() throws IOException {
        assertSuccess(null, runSample("run/Factorial.on"));
    }

    // runs Generics.on
    @Test public void runsGenerics() throws IOException {
        assertSuccess(null, runSample("run/Generics.on"));
    }

    // runs List.on
    @Test public void runsList() throws IOException {
        assertSuccess(null, runSample("run/List.on"));
    }

    // runs Array.on
    @Test public void runsArray() throws IOException {
        assertSuccess(null, runSample("run/Array.on"));
    }

    // runs StringCat.on
    @Test public void runsStringCat() throws IOException {
        assertSuccess(null, runSample("run/StringCat.on"));
    }

    // runs Foreach.on
    @Test public void runsForeach() throws IOException {
        assertSuccess(null, runSample("run/Foreach.on"));
    }

    // runs Hello.on
    @Test public void runsHello() throws IOException {
        assertSuccess(null, runSample("run/Hello.on"));
    }

    // runs NullSafety.on
    @Test public void runsNullSafety() throws IOException {
        assertSuccess(null, runSample("run/NullSafety.on"));
    }

    // runs StaticImports.on
    @Test public void runsStaticImports() throws IOException {
        assertSuccess(null, runSample("run/StaticImports.on"));
    }

    // runs DataPipeline.on
    @Test public void runsDataPipeline() throws IOException {
        assertSuccess(null, runSample("run/DataPipeline.on"));
    }

    // runs Delegation.on
    @Test public void runsDelegation() throws IOException {
        assertSuccess(null, runSample("run/Delegation.on"));
    }

    // runs Extension.on
    @Test public void runsExtension() throws IOException {
        assertSuccess(null, runSample("run/Extension.on"));
    }

    // runs ExprEval.on
    @Test public void runsExprEval() throws IOException {
        assertSuccess(null, runSample("run/ExprEval.on"));
    }

    // runs Trie.on
    @Test public void runsTrie() throws IOException {
        assertSuccess(null, runSample("run/Trie.on"));
    }

    // runs RegexEngine.on
    @Test public void runsRegexEngine() throws IOException {
        assertSuccess(null, runSample("run/RegexEngine.on"));
    }

    // runs JavaGenerics.on
    @Test public void runsJavaGenerics() throws IOException {
        assertSuccess(null, runSample("run/JavaGenerics.on"));
    }

    // runs Bean.on
    @Test public void runsBean() throws IOException {
        assertSuccess(null, runSample("run/Bean.on"));
    }

    // runs ResultValidation.on
    @Test public void runsResultValidation() throws IOException {
        assertSuccess(null, runSample("run/ResultValidation.on"));
    }

    // runs ShapeProcessor.on
    @Test public void runsShapeProcessor() throws IOException {
        assertSuccess(null, runSample("run/ShapeProcessor.on"));
    }

    // runs OrderReport.on
    @Test public void runsOrderReport() throws IOException {
        assertSuccess(null, runSample("run/OrderReport.on"));
    }

    // runs RegexLogParser.on
    @Test public void runsRegexLogParser() throws IOException {
        assertSuccess("Average response time: 65ms", runSample("run/RegexLogParser.on"));
    }

    // runs SchemePrefix.on
    @Test public void runsSchemePrefix() throws IOException {
        assertSuccess(null, runSample("run/SchemePrefix.on"));
    }

    // runs TextAnalyzer.on
    @Test public void runsTextAnalyzer() throws IOException {
        assertSuccess(null, runSample("run/TextAnalyzer.on"));
    }

    // runs StatsApp.on
    @Test public void runsStatsApp() throws IOException {
        assertSuccess(null, runSample("run/StatsApp.on"));
    }

    // runs TodoManager.on
    @Test public void runsTodoManager() throws IOException {
        assertSuccess(null, runSample("run/TodoManager.on"));
    }

    // runs UnitConverter.on
    @Test public void runsUnitConverter() throws IOException {
        assertSuccess(null, runSample("run/UnitConverter.on"));
    }

    // runs ConfigApp.on
    @Test public void runsConfigApp() throws IOException {
        assertSuccess(null, runSample("run/ConfigApp.on"));
    }

    // runs JsonYamlShapeDemo.on
    @Test public void runsJsonYamlShapeDemo() throws IOException {
        assertSuccess(0, runSample("run/JsonYamlShapeDemo.on"));
    }

    // runs ShapeFirst.on
    @Test public void runsShapeFirst() throws IOException {
        assertSuccess(null, runSample("run/ShapeFirst.on"));
    }

    // runs HttpJsonClient.on with no args (usage message, no network call)
    @Test public void runsHttpJsonClient() throws IOException {
        assertSuccess("Usage: HttpJsonClient <url>", runSample("run/HttpJsonClient.on"));
    }

    // runs AsyncDownloader.on
    @Test public void runsAsyncDownloader() throws IOException {
        assertSuccess(null, runSample("run/AsyncDownloader.on"));
    }

    // runs JsonApiClient.on (network call falls back gracefully when unreachable)
    @Test public void runsJsonApiClient() throws IOException {
        assertSuccess(null, runSample("run/JsonApiClient.on"));
    }

    // runs ShellPipeline.on
    @Test public void runsShellPipeline() throws IOException {
        // The sample is a POSIX shell demo: it writes /tmp and runs wc, sh, sort and head.
        // Windows has none of them on a plain PATH, so the run is skipped there, not faked.
        assumeFalse("ShellPipeline.on needs a POSIX shell and coreutils (wc, sh, sort, head)", System.getProperty("os.name").startsWith("Windows"));
        assertSuccess(null, runSample("run/ShellPipeline.on"));
    }

    // runs Select.on
    @Test public void runsSelect() throws IOException {
        assertSuccess(null, runSample("run/Select.on"));
    }

    // runs LineCounter.on
    @Test public void runsLineCounter() throws IOException {
        assertSuccess(null, runSample("run/LineCounter.on"));
    }

    // runs GuessNumber.on: EOF on the first prompt exits immediately regardless of the random answer
    @Test public void runsGuessNumber() throws IOException {
        assertSuccess(null, runSampleWithStdin("run/GuessNumber.on", ""));
    }

    // runs LineFilter.on
    @Test public void runsLineFilter() throws IOException {
        assertSuccess(null, runSampleWithStdin("run/LineFilter.on", "hello\nworld\n"));
    }

    // runs TodoApp.on: add, list, done, then quit
    @Test public void runsTodoApp() throws IOException {
        assertSuccess(null, runSampleWithStdin("run/TodoApp.on", "add buy milk\nlist\ndone 1\nlist\nquit\n"));
    }

    // runs ReadLine.on, reading its answer via onion.IO from the redirected stdin
    @Test public void runsReadLine() throws IOException {
        var output = capture("run/ReadLine.on", "hello there\n");
        assertTrue(output, output.contains("You input: hello there"));
    }

    // runs SpellCheck.on
    @Test public void runsSpellCheck() throws IOException {
        assertSuccess(null, runSample("run/SpellCheck.on"));
    }

    // runs WeatherReport.on
    @Test public void runsWeatherReport() throws IOException {
        assertSuccess(null, runSample("run/WeatherReport.on"));
    }

    // runs SprintPlanner.on
    @Test public void runsSprintPlanner() throws IOException {
        assertSuccess(null, runSample("run/SprintPlanner.on"));
    }

    // runs ClinicRecords.on
    @Test public void runsClinicRecords() throws IOException {
        assertSuccess(null, runSample("run/ClinicRecords.on"));
    }

    // runs GradeReport.on
    @Test public void runsGradeReport() throws IOException {
        assertSuccess(null, runSample("run/GradeReport.on"));
    }

    // runs SocialNetwork.on
    @Test public void runsSocialNetwork() throws IOException {
        assertSuccess(null, runSample("run/SocialNetwork.on"));
    }

    // runs TextAnalytics.on
    @Test public void runsTextAnalytics() throws IOException {
        assertSuccess(null, runSample("run/TextAnalytics.on"));
    }

    // runs PetShelter.on
    @Test public void runsPetShelter() throws IOException {
        assertSuccess(null, runSample("run/PetShelter.on"));
    }

    // runs PerfReview.on
    @Test public void runsPerfReview() throws IOException {
        assertSuccess(null, runSample("run/PerfReview.on"));
    }

    // runs GameOfLife.on
    @Test public void runsGameOfLife() throws IOException {
        assertSuccess(null, runSample("run/GameOfLife.on"));
    }

    // runs RecipeBook.on
    @Test public void runsRecipeBook() throws IOException {
        assertSuccess(null, runSample("run/RecipeBook.on"));
    }

    // runs MusicFestival.on
    @Test public void runsMusicFestival() throws IOException {
        assertSuccess(null, runSample("run/MusicFestival.on"));
    }

    // runs LibrarySystem.on
    @Test public void runsLibrarySystem() throws IOException {
        assertSuccess(null, runSample("run/LibrarySystem.on"));
    }

    // runs PharmacySystem.on
    @Test public void runsPharmacySystem() throws IOException {
        assertSuccess(null, runSample("run/PharmacySystem.on"));
    }

    // runs PropertyManager.on
    @Test public void runsPropertyManager() throws IOException {
        assertSuccess(null, runSample("run/PropertyManager.on"));
    }

    // runs BankLedger.on
    @Test public void runsBankLedger() throws IOException {
        assertSuccess(null, runSample("run/BankLedger.on"));
    }

    // runs Inventory.on
    @Test public void runsInventory() throws IOException {
        assertSuccess(null, runSample("run/Inventory.on"));
    }

    // runs MathParser.on
    @Test public void runsMathParser() throws IOException {
        assertSuccess(null, runSample("run/MathParser.on"));
    }

    // runs TicTacToe.on
    @Test public void runsTicTacToe() throws IOException {
        assertSuccess(null, runSample("run/TicTacToe.on"));
    }

    // runs GraphAlgorithms.on
    @Test public void runsGraphAlgorithms() throws IOException {
        assertSuccess(null, runSample("run/GraphAlgorithms.on"));
    }

    // runs GradeBook.on
    @Test public void runsGradeBook() throws IOException {
        assertSuccess(null, runSample("run/GradeBook.on"));
    }

    // runs GraphSearch.on
    @Test public void runsGraphSearch() throws IOException {
        assertSuccess(null, runSample("run/GraphSearch.on"));
    }

    // runs InventoryReport.on
    @Test public void runsInventoryReport() throws IOException {
        assertSuccess(null, runSample("run/InventoryReport.on"));
    }

    // runs BudgetTracker.on
    @Test public void runsBudgetTracker() throws IOException {
        assertSuccess(null, runSample("run/BudgetTracker.on"));
    }

    // runs CensusAnalyzer.on
    @Test public void runsCensusAnalyzer() throws IOException {
        assertSuccess(null, runSample("run/CensusAnalyzer.on"));
    }

    // runs AirlineReservation.on
    @Test public void runsAirlineReservation() throws IOException {
        assertSuccess(null, runSample("run/AirlineReservation.on"));
    }

    // runs AuctionHouse.on
    @Test public void runsAuctionHouse() throws IOException {
        assertSuccess(null, runSample("run/AuctionHouse.on"));
    }

    // runs BankSystem.on
    @Test public void runsBankSystem() throws IOException {
        assertSuccess(null, runSample("run/BankSystem.on"));
    }

    // runs Blackjack.on
    @Test public void runsBlackjack() throws IOException {
        assertSuccess(null, runSample("run/Blackjack.on"));
    }

    // runs BookClub.on
    @Test public void runsBookClub() throws IOException {
        assertSuccess(null, runSample("run/BookClub.on"));
    }

    // runs BugTracker.on
    @Test public void runsBugTracker() throws IOException {
        assertSuccess(null, runSample("run/BugTracker.on"));
    }

    // runs CarRentalFleet.on
    @Test public void runsCarRentalFleet() throws IOException {
        assertSuccess(null, runSample("run/CarRentalFleet.on"));
    }

    // runs CinemaBooking.on
    @Test public void runsCinemaBooking() throws IOException {
        assertSuccess(null, runSample("run/CinemaBooking.on"));
    }

    // runs CipherSuite.on
    @Test public void runsCipherSuite() throws IOException {
        assertSuccess(null, runSample("run/CipherSuite.on"));
    }

    // runs ConferenceSchedule.on
    @Test public void runsConferenceSchedule() throws IOException {
        assertSuccess(null, runSample("run/ConferenceSchedule.on"));
    }

    // runs ConwayLife.on
    @Test public void runsConwayLife() throws IOException {
        assertSuccess(null, runSample("run/ConwayLife.on"));
    }

    // runs CourseRegistration.on
    @Test public void runsCourseRegistration() throws IOException {
        assertSuccess(null, runSample("run/CourseRegistration.on"));
    }

    // runs DoctorScheduler.on
    @Test public void runsDoctorScheduler() throws IOException {
        assertSuccess(null, runSample("run/DoctorScheduler.on"));
    }

    // runs EspressoShop.on
    @Test public void runsEspressoShop() throws IOException {
        assertSuccess(null, runSample("run/EspressoShop.on"));
    }

    // runs EventTicketing.on
    @Test public void runsEventTicketing() throws IOException {
        assertSuccess(null, runSample("run/EventTicketing.on"));
    }

    // runs FitnessTracker.on
    @Test public void runsFitnessTracker() throws IOException {
        assertSuccess(null, runSample("run/FitnessTracker.on"));
    }

    // runs FleetManager.on
    @Test public void runsFleetManager() throws IOException {
        assertSuccess(null, runSample("run/FleetManager.on"));
    }

    // runs HRSystem.on
    @Test public void runsHRSystem() throws IOException {
        assertSuccess(null, runSample("run/HRSystem.on"));
    }

    // runs HotelReservation.on
    @Test public void runsHotelReservation() throws IOException {
        assertSuccess(null, runSample("run/HotelReservation.on"));
    }

    // runs HuffmanCoding.on
    @Test public void runsHuffmanCoding() throws IOException {
        assertSuccess(null, runSample("run/HuffmanCoding.on"));
    }

    // runs InventoryManager.on
    @Test public void runsInventoryManager() throws IOException {
        assertSuccess(null, runSample("run/InventoryManager.on"));
    }

    // runs JobScheduler.on
    @Test public void runsJobScheduler() throws IOException {
        assertSuccess(null, runSample("run/JobScheduler.on"));
    }

    // runs KingdomSim.on
    @Test public void runsKingdomSim() throws IOException {
        assertSuccess(null, runSample("run/KingdomSim.on"));
    }

    // runs LibraryCatalog.on
    @Test public void runsLibraryCatalog() throws IOException {
        assertSuccess(null, runSample("run/LibraryCatalog.on"));
    }

    // runs LogAnalytics.on
    @Test public void runsLogAnalytics() throws IOException {
        assertSuccess(null, runSample("run/LogAnalytics.on"));
    }

    // runs AccessLogAnalyzer.on and reports deterministic aggregate stats
    @Test public void runsAccessLogAnalyzer() throws IOException {
        var output = capture("run/AccessLogAnalyzer.on", "");
        assertTrue(output, output.contains("Parsed 15 entries"));
        assertTrue(output, output.contains("Total requests : 15"));
        assertTrue(output, output.contains("Successful     : 9 (60.0%)"));
        assertTrue(output, output.contains("Errors         : 5 (33.3%)"));
        assertTrue(output, output.contains("Total bytes    : 25353"));
        assertTrue(output, output.contains("/api/data                            3 hits  33.0% err  avg 5896.0 B"));
        assertTrue(output, output.contains("192.168.1.10       5 req  2 err"));
        assertTrue(output, output.contains("[ALERT] 192.168.1.10 -- multiple errors detected"));
        assertTrue(output, output.contains("[ALERT] 10.0.0.99 -- multiple errors detected"));
        assertTrue(output, output.contains("Last error from 192.168.1.10: 500 GET /api/data"));
        assertTrue(output, output.contains("Successes: 9   Failures: 6"));
        assertTrue(output, output.contains("Recursive total bytes: 25353"));
        assertTrue(output, output.contains("Analysis complete."));
    }

    // runs TryCatchEdgeCases.on
    @Test public void runsTryCatchEdgeCases() throws IOException {
        assertSuccess(138, runSample("run/TryCatchEdgeCases.on"));
    }

    // runs ChemCalculator.on
    @Test public void runsChemCalculator() throws IOException {
        assertSuccess(null, runSample("run/ChemCalculator.on"));
    }

    // runs CodeContest.on
    @Test public void runsCodeContest() throws IOException {
        assertSuccess(null, runSample("run/CodeContest.on"));
    }

    // runs CryptoPortfolio.on
    @Test public void runsCryptoPortfolio() throws IOException {
        assertSuccess(null, runSample("run/CryptoPortfolio.on"));
    }

    // runs DependencyResolver.on
    @Test public void runsDependencyResolver() throws IOException {
        assertSuccess(null, runSample("run/DependencyResolver.on"));
    }

    // runs DnaAnalyzer.on
    @Test public void runsDnaAnalyzer() throws IOException {
        assertSuccess(null, runSample("run/DnaAnalyzer.on"));
    }

    // runs ElevatorDispatcher.on
    @Test public void runsElevatorDispatcher() throws IOException {
        assertSuccess(null, runSample("run/ElevatorDispatcher.on"));
    }

    // runs GenericLeaderboard.on
    @Test public void runsGenericLeaderboard() throws IOException {
        assertSuccess(null, runSample("run/GenericLeaderboard.on"));
    }

    // runs GeneticSequencer.on
    @Test public void runsGeneticSequencer() throws IOException {
        assertSuccess(null, runSample("run/GeneticSequencer.on"));
    }

    // runs HospitalWard.on
    @Test public void runsHospitalWard() throws IOException {
        assertSuccess(null, runSample("run/HospitalWard.on"));
    }

    // runs InsuranceClaims.on
    @Test public void runsInsuranceClaims() throws IOException {
        assertSuccess(null, runSample("run/InsuranceClaims.on"));
    }

    // runs KaraokeNight.on
    @Test public void runsKaraokeNight() throws IOException {
        assertSuccess(null, runSample("run/KaraokeNight.on"));
    }

    // runs MarkdownConverter.on
    @Test public void runsMarkdownConverter() throws IOException {
        assertSuccess(null, runSample("run/MarkdownConverter.on"));
    }

    // runs MiniTypeChecker.on
    @Test public void runsMiniTypeChecker() throws IOException {
        assertSuccess(null, runSample("run/MiniTypeChecker.on"));
    }

    // runs NetworkMonitor.on
    @Test public void runsNetworkMonitor() throws IOException {
        assertSuccess(null, runSample("run/NetworkMonitor.on"));
    }

    // runs PlantCare.on
    @Test public void runsPlantCare() throws IOException {
        assertSuccess(null, runSample("run/PlantCare.on"));
    }

    // runs RecipeVault.on
    @Test public void runsRecipeVault() throws IOException {
        assertSuccess(null, runSample("run/RecipeVault.on"));
    }

    // runs RuleEngine.on
    @Test public void runsRuleEngine() throws IOException {
        assertSuccess(null, runSample("run/RuleEngine.on"));
    }

    // runs SortAlgorithms.on
    @Test public void runsSortAlgorithms() throws IOException {
        assertSuccess(null, runSample("run/SortAlgorithms.on"));
    }

    // runs SupplyChain.on
    @Test public void runsSupplyChain() throws IOException {
        assertSuccess(null, runSample("run/SupplyChain.on"));
    }

    // runs TransitPlanner.on
    @Test public void runsTransitPlanner() throws IOException {
        assertSuccess(null, runSample("run/TransitPlanner.on"));
    }

    // runs Automaton.on
    @Test public void runsAutomaton() throws IOException {
        assertSuccess(null, runSample("run/Automaton.on"));
    }

    // runs EmployeeManager.on
    @Test public void runsEmployeeManager() throws IOException {
        assertSuccess(null, runSample("run/EmployeeManager.on"));
    }

    // runs ExpenseAuditor.on: audits expenses and writes a report
    @Test public void runsExpenseAuditor() throws IOException {
        var dir = scratch.newFolder().toPath();
        var src = dir.resolve("expenses.txt"); var out = dir.resolve("report.txt");
        Files.writeString(src, "2026-01-05|Travel|120.50|taxi to airport\n2026-01-06|Meals|500.00|team dinner\n");
        assertSuccess(0, runSample("run/ExpenseAuditor.on", src.toString(), out.toString()));
        var report = Files.readString(out);
        assertFalse(report, report.isEmpty());
    }

    // runs GameStore.on
    @Test public void runsGameStore() throws IOException {
        assertSuccess(null, runSample("run/GameStore.on"));
    }

    // runs MatrixCalc.on
    @Test public void runsMatrixCalc() throws IOException {
        assertSuccess(null, runSample("run/MatrixCalc.on"));
    }

    // runs MazeSolver.on
    @Test public void runsMazeSolver() throws IOException {
        assertSuccess(null, runSample("run/MazeSolver.on"));
    }

    // runs MiniRpg.on
    @Test public void runsMiniRpg() throws IOException {
        assertSuccess(null, runSample("run/MiniRpg.on"));
    }

    // runs MovieRecommender.on
    @Test public void runsMovieRecommender() throws IOException {
        assertSuccess(null, runSample("run/MovieRecommender.on"));
    }

    // runs MuseumCollection.on
    @Test public void runsMuseumCollection() throws IOException {
        assertSuccess(null, runSample("run/MuseumCollection.on"));
    }

    // runs MusicLibrary.on
    @Test public void runsMusicLibrary() throws IOException {
        assertSuccess(null, runSample("run/MusicLibrary.on"));
    }

    // runs NationalParkTracker.on
    @Test public void runsNationalParkTracker() throws IOException {
        assertSuccess(null, runSample("run/NationalParkTracker.on"));
    }

    // runs NutritionTracker.on
    @Test public void runsNutritionTracker() throws IOException {
        assertSuccess(null, runSample("run/NutritionTracker.on"));
    }

    // runs ParkingGarage.on
    @Test public void runsParkingGarage() throws IOException {
        assertSuccess(null, runSample("run/ParkingGarage.on"));
    }

    // runs PayrollReport.on
    @Test public void runsPayrollReport() throws IOException {
        assertSuccess(null, runSample("run/PayrollReport.on"));
    }

    // runs PlaylistManager.on
    @Test public void runsPlaylistManager() throws IOException {
        assertSuccess(null, runSample("run/PlaylistManager.on"));
    }

    // runs PokerHands.on
    @Test public void runsPokerHands() throws IOException {
        assertSuccess(null, runSample("run/PokerHands.on"));
    }

    // runs RankedChoice.on
    @Test public void runsRankedChoice() throws IOException {
        assertSuccess(null, runSample("run/RankedChoice.on"));
    }

    // runs RecipeManager.on
    @Test public void runsRecipeManager() throws IOException {
        assertSuccess(null, runSample("run/RecipeManager.on"));
    }

    // runs RestaurantOrders.on
    @Test public void runsRestaurantOrders() throws IOException {
        assertSuccess(null, runSample("run/RestaurantOrders.on"));
    }

    // runs ShipmentTracker.on
    @Test public void runsShipmentTracker() throws IOException {
        assertSuccess(null, runSample("run/ShipmentTracker.on"));
    }

    // runs ShoppingCart.on
    @Test public void runsShoppingCart() throws IOException {
        assertSuccess(null, runSample("run/ShoppingCart.on"));
    }

    // runs SnippetLibrary.on
    @Test public void runsSnippetLibrary() throws IOException {
        assertSuccess(null, runSample("run/SnippetLibrary.on"));
    }

    // runs SortingShowcase.on
    @Test public void runsSortingShowcase() throws IOException {
        assertSuccess(null, runSample("run/SortingShowcase.on"));
    }

    // runs SpaceMission.on
    @Test public void runsSpaceMission() throws IOException {
        assertSuccess(null, runSample("run/SpaceMission.on"));
    }

    // runs StockPortfolio.on
    @Test public void runsStockPortfolio() throws IOException {
        assertSuccess(null, runSample("run/StockPortfolio.on"));
    }

    // runs StudentGradeBook.on
    @Test public void runsStudentGradeBook() throws IOException {
        assertSuccess(null, runSample("run/StudentGradeBook.on"));
    }

    // runs Sudoku.on
    @Test public void runsSudoku() throws IOException {
        assertSuccess(null, runSample("run/Sudoku.on"));
    }

    // runs SudokuSolver.on
    @Test public void runsSudokuSolver() throws IOException {
        assertSuccess(null, runSample("run/SudokuSolver.on"));
    }

    // runs TaskPlanner.on
    @Test public void runsTaskPlanner() throws IOException {
        assertSuccess(null, runSample("run/TaskPlanner.on"));
    }

    // runs TimesheetTracker.on
    @Test public void runsTimesheetTracker() throws IOException {
        assertSuccess(null, runSample("run/TimesheetTracker.on"));
    }

    // runs TournamentStandings.on
    @Test public void runsTournamentStandings() throws IOException {
        assertSuccess(null, runSample("run/TournamentStandings.on"));
    }

    // runs TournamentTracker.on
    @Test public void runsTournamentTracker() throws IOException {
        assertSuccess(null, runSample("run/TournamentTracker.on"));
    }

    // runs LambdaArrows.on
    @Test public void runsLambdaArrows() throws IOException {
        assertSuccess(null, runSample("run/LambdaArrows.on"));
    }

    // runs VirtualMachine.on
    @Test public void runsVirtualMachine() throws IOException {
        assertSuccess(null, runSample("run/VirtualMachine.on"));
    }

    // runs CacheSimulator.on
    @Test public void runsCacheSimulator() throws IOException {
        assertSuccess(null, runSample("run/CacheSimulator.on"));
    }

    // runs VirtualShell.on
    @Test public void runsVirtualShell() throws IOException {
        assertSuccess(null, runSample("run/VirtualShell.on"));
    }

    // runs ObservatoryLog.on
    @Test public void runsObservatoryLog() throws IOException {
        assertTrue(runSample("run/ObservatoryLog.on").succeeded());
    }

    // runs MiniWebService.on: it answers its own requests and stops
    @Test public void runsMiniWebService() throws IOException {
        // Binds port 0 on localhost, so this needs no fixed port and is not reachable from
        // the network. The assertions cover the regex route capturing its group, the
        // catch-all falling through to 404, and -- because a non-daemon handler pool would
        // keep the JVM alive after `main` returned -- that the program actually terminates.
        var output = capture("run/MiniWebService.on", "");
        assertTrue(output, output.contains("/health -> HTTP/1.1 200 OK | ok"));
        assertTrue(output, output.contains("/users/42 -> HTTP/1.1 200 OK | {\"id\": 42}"));
        assertTrue(output, output.contains("/missing -> HTTP/1.1 404 Not Found | Not Found"));
        assertTrue(output, output.contains("stopped"));
    }

    // runs AnagramSolver.on
    @Test public void runsAnagramSolver() throws IOException {
        assertSuccess(null, runSample("run/AnagramSolver.on"));
    }

    // runs AntColony.on
    @Test public void runsAntColony() throws IOException {
        assertSuccess(null, runSample("run/AntColony.on"));
    }

    // runs AstronomyCatalog.on
    @Test public void runsAstronomyCatalog() throws IOException {
        assertSuccess(null, runSample("run/AstronomyCatalog.on"));
    }

    // runs BattleshipSim.on
    @Test public void runsBattleshipSim() throws IOException {
        assertSuccess(null, runSample("run/BattleshipSim.on"));
    }

    // runs BinaryHeap.on
    @Test public void runsBinaryHeap() throws IOException {
        assertSuccess(null, runSample("run/BinaryHeap.on"));
    }

    // runs Blockchain.on
    @Test public void runsBlockchain() throws IOException {
        assertSuccess(null, runSample("run/Blockchain.on"));
    }

    // runs BowlingGame.on
    @Test public void runsBowlingGame() throws IOException {
        assertSuccess(null, runSample("run/BowlingGame.on"));
    }

    // runs BrainFuck.on
    @Test public void runsBrainFuck() throws IOException {
        assertSuccess(null, runSample("run/BrainFuck.on"));
    }

    // runs BuildSim.on
    @Test public void runsBuildSim() throws IOException {
        assertSuccess(null, runSample("run/BuildSim.on"));
    }

    // runs CalendarManager.on
    @Test public void runsCalendarManager() throws IOException {
        assertSuccess(null, runSample("run/CalendarManager.on"));
    }

    // runs CellularAutomata.on
    @Test public void runsCellularAutomata() throws IOException {
        assertSuccess(null, runSample("run/CellularAutomata.on"));
    }

    // runs Chess.on
    @Test public void runsChess() throws IOException {
        assertSuccess(null, runSample("run/Chess.on"));
    }

    // runs CircuitBreakerSim.on
    @Test public void runsCircuitBreakerSim() throws IOException {
        assertSuccess(null, runSample("run/CircuitBreakerSim.on"));
    }

    // runs CircuitSimulator.on
    @Test public void runsCircuitSimulator() throws IOException {
        assertSuccess(null, runSample("run/CircuitSimulator.on"));
    }

    // runs ColorPalette.on
    @Test public void runsColorPalette() throws IOException {
        assertSuccess(null, runSample("run/ColorPalette.on"));
    }

    // runs CommitAnalyzer.on
    @Test public void runsCommitAnalyzer() throws IOException {
        assertSuccess(null, runSample("run/CommitAnalyzer.on"));
    }

    // runs ConnectFour.on
    @Test public void runsConnectFour() throws IOException {
        assertSuccess(null, runSample("run/ConnectFour.on"));
    }

    // runs ContactBook.on
    @Test public void runsContactBook() throws IOException {
        assertSuccess(null, runSample("run/ContactBook.on"));
    }

    // runs CPUScheduler.on
    @Test public void runsCPUScheduler() throws IOException {
        assertSuccess(null, runSample("run/CPUScheduler.on"));
    }

    // runs CronScheduler.on
    @Test public void runsCronScheduler() throws IOException {
        assertSuccess(null, runSample("run/CronScheduler.on"));
    }

    // runs CryptArithmetic.on
    @Test public void runsCryptArithmetic() throws IOException {
        assertSuccess(null, runSample("run/CryptArithmetic.on"));
    }

    // runs CustomerLoyalty.on
    @Test public void runsCustomerLoyalty() throws IOException {
        assertSuccess(null, runSample("run/CustomerLoyalty.on"));
    }

    // runs DNAAnalysis.on
    @Test public void runsDNAAnalysis() throws IOException {
        assertSuccess(null, runSample("run/DNAAnalysis.on"));
    }

    // runs DiscreteEventSim.on
    @Test public void runsDiscreteEventSim() throws IOException {
        assertSuccess(null, runSample("run/DiscreteEventSim.on"));
    }

    // runs DpShowcase.on
    @Test public void runsDpShowcase() throws IOException {
        assertSuccess(null, runSample("run/DpShowcase.on"));
    }

    // runs DungeonCrawler.on
    @Test public void runsDungeonCrawler() throws IOException {
        assertSuccess(null, runSample("run/DungeonCrawler.on"));
    }

    // runs EpidemiologySim.on
    @Test public void runsEpidemiologySim() throws IOException {
        assertSuccess(null, runSample("run/EpidemiologySim.on"));
    }

    // runs ExpenseAnalyzer.on
    @Test public void runsExpenseAnalyzer() throws IOException {
        assertSuccess(null, runSample("run/ExpenseAnalyzer.on"));
    }

    // runs ExpenseTracker.on
    @Test public void runsExpenseTracker() throws IOException {
        assertSuccess(null, runSample("run/ExpenseTracker.on"));
    }

    // runs FamilyTree.on
    @Test public void runsFamilyTree() throws IOException {
        assertSuccess(null, runSample("run/FamilyTree.on"));
    }

    // runs FileSystemSim.on
    @Test public void runsFileSystemSim() throws IOException {
        assertSuccess(null, runSample("run/FileSystemSim.on"));
    }

    // runs FinanceTracker.on
    @Test public void runsFinanceTracker() throws IOException {
        assertSuccess(null, runSample("run/FinanceTracker.on"));
    }

    // runs FlashcardDeck.on
    @Test public void runsFlashcardDeck() throws IOException {
        assertSuccess(null, runSample("run/FlashcardDeck.on"));
    }

    // runs FlightDelayReport.on
    @Test public void runsFlightDelayReport() throws IOException {
        assertSuccess(null, runSample("run/FlightDelayReport.on"));
    }

    // runs ForthMachine.on
    @Test public void runsForthMachine() throws IOException {
        assertSuccess(null, runSample("run/ForthMachine.on"));
    }

    // runs FullTextSearch.on
    @Test public void runsFullTextSearch() throws IOException {
        assertSuccess(null, runSample("run/FullTextSearch.on"));
    }

    // runs GeneticAlgorithm.on
    @Test public void runsGeneticAlgorithm() throws IOException {
        assertSuccess(null, runSample("run/GeneticAlgorithm.on"));
    }

    // runs GraphPathfinder.on
    @Test public void runsGraphPathfinder() throws IOException {
        assertSuccess(null, runSample("run/GraphPathfinder.on"));
    }

    // runs HMTypeInference.on
    @Test public void runsHMTypeInference() throws IOException {
        assertSuccess(null, runSample("run/HMTypeInference.on"));
    }

    // runs HabitTracker.on
    @Test public void runsHabitTracker() throws IOException {
        assertSuccess(null, runSample("run/HabitTracker.on"));
    }

    // runs HuffmanCode.on
    @Test public void runsHuffmanCode() throws IOException {
        assertSuccess(null, runSample("run/HuffmanCode.on"));
    }

    // runs IntervalCalendar.on
    @Test public void runsIntervalCalendar() throws IOException {
        assertSuccess(null, runSample("run/IntervalCalendar.on"));
    }

    // runs Kalah.on
    @Test public void runsKalah() throws IOException {
        assertSuccess(null, runSample("run/Kalah.on"));
    }

    // runs KnapsackAdvisor.on
    @Test public void runsKnapsackAdvisor() throws IOException {
        assertSuccess(null, runSample("run/KnapsackAdvisor.on"));
    }

    // runs LSystem.on
    @Test public void runsLSystem() throws IOException {
        assertSuccess(null, runSample("run/LSystem.on"));
    }

    // runs LambdaCalc.on
    @Test public void runsLambdaCalc() throws IOException {
        assertSuccess(null, runSample("run/LambdaCalc.on"));
    }

    // runs LispInterp.on
    @Test public void runsLispInterp() throws IOException {
        assertSuccess(null, runSample("run/LispInterp.on"));
    }

    // runs LogCorrelator.on
    @Test public void runsLogCorrelator() throws IOException {
        assertSuccess(null, runSample("run/LogCorrelator.on"));
    }

    // runs LogDispatch.on
    @Test public void runsLogDispatch() throws IOException {
        assertSuccess(null, runSample("run/LogDispatch.on"));
    }

    // runs Mandelbrot.on
    @Test public void runsMandelbrot() throws IOException {
        assertSuccess(null, runSample("run/Mandelbrot.on"));
    }

    // runs MarkovText.on
    @Test public void runsMarkovText() throws IOException {
        assertSuccess(null, runSample("run/MarkovText.on"));
    }

    // runs Mastermind.on
    @Test public void runsMastermind() throws IOException {
        assertSuccess(null, runSample("run/Mastermind.on"));
    }

    // runs MaxFlow.on
    @Test public void runsMaxFlow() throws IOException {
        assertSuccess(null, runSample("run/MaxFlow.on"));
    }

    // runs Measurements.on
    @Test public void runsMeasurements() throws IOException {
        assertSuccess(null, runSample("run/Measurements.on"));
    }

    // runs Minesweeper.on
    @Test public void runsMinesweeper() throws IOException {
        assertSuccess(null, runSample("run/Minesweeper.on"));
    }

    // runs MinesweeperSim.on
    @Test public void runsMinesweeperSim() throws IOException {
        assertSuccess(null, runSample("run/MinesweeperSim.on"));
    }

    // runs MiniGit.on
    @Test public void runsMiniGit() throws IOException {
        assertSuccess(null, runSample("run/MiniGit.on"));
    }

    // runs MiniSQL.on
    @Test public void runsMiniSQL() throws IOException {
        assertSuccess(null, runSample("run/MiniSQL.on"));
    }

    // runs MiniVcs.on
    @Test public void runsMiniVcs() throws IOException {
        assertSuccess(null, runSample("run/MiniVcs.on"));
    }

    // runs MorseCode.on
    @Test public void runsMorseCode() throws IOException {
        assertSuccess(null, runSample("run/MorseCode.on"));
    }

    // runs MortgageCalc.on
    @Test public void runsMortgageCalc() throws IOException {
        assertSuccess(null, runSample("run/MortgageCalc.on"));
    }

    // runs MusicEngine.on
    @Test public void runsMusicEngine() throws IOException {
        assertSuccess(null, runSample("run/MusicEngine.on"));
    }

    // runs MusicTheory.on
    @Test public void runsMusicTheory() throws IOException {
        assertSuccess(null, runSample("run/MusicTheory.on"));
    }

    // runs NetCidr.on
    @Test public void runsNetCidr() throws IOException {
        assertSuccess(null, runSample("run/NetCidr.on"));
    }

    // runs NetFlowAnalyzer.on
    @Test public void runsNetFlowAnalyzer() throws IOException {
        assertSuccess(null, runSample("run/NetFlowAnalyzer.on"));
    }

    // runs NeuralNet.on
    @Test public void runsNeuralNet() throws IOException {
        assertSuccess(null, runSample("run/NeuralNet.on"));
    }

    // runs NumberFormats.on
    @Test public void runsNumberFormats() throws IOException {
        assertSuccess(null, runSample("run/NumberFormats.on"));
    }

    // runs NumberTheory.on
    @Test public void runsNumberTheory() throws IOException {
        assertSuccess(null, runSample("run/NumberTheory.on"));
    }

    // runs Othello.on
    @Test public void runsOthello() throws IOException {
        assertSuccess(null, runSample("run/Othello.on"));
    }

    // runs PackageDelivery.on
    @Test public void runsPackageDelivery() throws IOException {
        assertSuccess(null, runSample("run/PackageDelivery.on"));
    }

    // runs PackageInstaller.on
    @Test public void runsPackageInstaller() throws IOException {
        assertSuccess(null, runSample("run/PackageInstaller.on"));
    }

    // runs PacketInspector.on
    @Test public void runsPacketInspector() throws IOException {
        assertSuccess(null, runSample("run/PacketInspector.on"));
    }

    // runs ParallelCrawler.on
    @Test public void runsParallelCrawler() throws IOException {
        assertSuccess(null, runSample("run/ParallelCrawler.on"));
    }

    // runs ParticlePhysicsSim.on
    @Test public void runsParticlePhysicsSim() throws IOException {
        assertSuccess(null, runSample("run/ParticlePhysicsSim.on"));
    }

    // runs PasswordAnalyzer.on
    @Test public void runsPasswordAnalyzer() throws IOException {
        assertSuccess(null, runSample("run/PasswordAnalyzer.on"));
    }

    // runs PaymentProcessor.on
    @Test public void runsPaymentProcessor() throws IOException {
        assertSuccess(null, runSample("run/PaymentProcessor.on"));
    }

    // runs PersonalFinance.on
    @Test public void runsPersonalFinance() throws IOException {
        assertSuccess(null, runSample("run/PersonalFinance.on"));
    }

    // runs PetriNet.on
    @Test public void runsPetriNet() throws IOException {
        assertSuccess(null, runSample("run/PetriNet.on"));
    }

    // runs PhysicsSim.on
    @Test public void runsPhysicsSim() throws IOException {
        assertSuccess(null, runSample("run/PhysicsSim.on"));
    }

    // runs PilotLogbook.on
    @Test public void runsPilotLogbook() throws IOException {
        assertSuccess(null, runSample("run/PilotLogbook.on"));
    }

    // runs PolyCalc.on
    @Test public void runsPolyCalc() throws IOException {
        assertSuccess(null, runSample("run/PolyCalc.on"));
    }

    // runs PolynomialAlgebra.on
    @Test public void runsPolynomialAlgebra() throws IOException {
        assertSuccess(null, runSample("run/PolynomialAlgebra.on"));
    }

    // runs PowerGrid.on
    @Test public void runsPowerGrid() throws IOException {
        assertSuccess(null, runSample("run/PowerGrid.on"));
    }

    // runs PrintShop.on
    @Test public void runsPrintShop() throws IOException {
        assertSuccess(null, runSample("run/PrintShop.on"));
    }

    // runs ProbDataStructures.on
    @Test public void runsProbDataStructures() throws IOException {
        assertSuccess(null, runSample("run/ProbDataStructures.on"));
    }

    // runs ProjectBuildAnalyzer.on
    @Test public void runsProjectBuildAnalyzer() throws IOException {
        assertSuccess(null, runSample("run/ProjectBuildAnalyzer.on"));
    }

    // runs ProjectTracker.on
    @Test public void runsProjectTracker() throws IOException {
        assertSuccess(null, runSample("run/ProjectTracker.on"));
    }

    // runs PropCheck.on
    @Test public void runsPropCheck() throws IOException {
        assertSuccess(null, runSample("run/PropCheck.on"));
    }

    // runs PropLogic.on
    @Test public void runsPropLogic() throws IOException {
        assertSuccess(null, runSample("run/PropLogic.on"));
    }

    // runs QueryEngine.on
    @Test public void runsQueryEngine() throws IOException {
        assertSuccess(null, runSample("run/QueryEngine.on"));
    }

    // runs RateLimiter.on
    @Test public void runsRateLimiter() throws IOException {
        assertSuccess(null, runSample("run/RateLimiter.on"));
    }

    // runs RationalCalc.on
    @Test public void runsRationalCalc() throws IOException {
        assertSuccess(null, runSample("run/RationalCalc.on"));
    }

    // runs RideSharePool.on
    @Test public void runsRideSharePool() throws IOException {
        assertSuccess(null, runSample("run/RideSharePool.on"));
    }

    // runs SatSolver.on
    @Test public void runsSatSolver() throws IOException {
        assertSuccess(null, runSample("run/SatSolver.on"));
    }

    // runs ScaleAnalyzer.on
    @Test public void runsScaleAnalyzer() throws IOException {
        assertSuccess(null, runSample("run/ScaleAnalyzer.on"));
    }

    // runs SemanticVersion.on
    @Test public void runsSemanticVersion() throws IOException {
        assertSuccess(null, runSample("run/SemanticVersion.on"));
    }

    // runs ShiftPlanner.on
    @Test public void runsShiftPlanner() throws IOException {
        assertSuccess(null, runSample("run/ShiftPlanner.on"));
    }

    // runs SimulatedAnnealing.on
    @Test public void runsSimulatedAnnealing() throws IOException {
        assertSuccess(null, runSample("run/SimulatedAnnealing.on"));
    }

    // runs SmartHome.on
    @Test public void runsSmartHome() throws IOException {
        assertSuccess(null, runSample("run/SmartHome.on"));
    }

    // runs SpaceStationLog.on
    @Test public void runsSpaceStationLog() throws IOException {
        assertSuccess(null, runSample("run/SpaceStationLog.on"));
    }

    // runs SpreadsheetCalc.on
    @Test public void runsSpreadsheetCalc() throws IOException {
        assertSuccess(null, runSample("run/SpreadsheetCalc.on"));
    }

    // runs SpreadsheetEngine.on
    @Test public void runsSpreadsheetEngine() throws IOException {
        assertSuccess(null, runSample("run/SpreadsheetEngine.on"));
    }

    // runs SuffixArray.on
    @Test public void runsSuffixArray() throws IOException {
        assertSuccess(null, runSample("run/SuffixArray.on"));
    }

    // runs SymbolicMath.on
    @Test public void runsSymbolicMath() throws IOException {
        assertSuccess(null, runSample("run/SymbolicMath.on"));
    }

    // runs TaxCalculator.on
    @Test public void runsTaxCalculator() throws IOException {
        assertSuccess(null, runSample("run/TaxCalculator.on"));
    }

    // runs TemplateEngine.on
    @Test public void runsTemplateEngine() throws IOException {
        assertSuccess(null, runSample("run/TemplateEngine.on"));
    }

    // runs TermRewriter.on
    @Test public void runsTermRewriter() throws IOException {
        assertSuccess(null, runSample("run/TermRewriter.on"));
    }

    // runs TerrainGenerator.on
    @Test public void runsTerrainGenerator() throws IOException {
        assertSuccess(null, runSample("run/TerrainGenerator.on"));
    }

    // runs TextDiff.on
    @Test public void runsTextDiff() throws IOException {
        assertSuccess(null, runSample("run/TextDiff.on"));
    }

    // runs TextTransformPipeline.on
    @Test public void runsTextTransformPipeline() throws IOException {
        assertSuccess(null, runSample("run/TextTransformPipeline.on"));
    }

    // runs TimeSeries.on
    @Test public void runsTimeSeries() throws IOException {
        assertSuccess(null, runSample("run/TimeSeries.on"));
    }

    // runs TollRoadBilling.on
    @Test public void runsTollRoadBilling() throws IOException {
        assertSuccess(null, runSample("run/TollRoadBilling.on"));
    }

    // runs TradeMatchingEngine.on
    @Test public void runsTradeMatchingEngine() throws IOException {
        assertSuccess(null, runSample("run/TradeMatchingEngine.on"));
    }

    // runs TrainDispatch.on
    @Test public void runsTrainDispatch() throws IOException {
        assertSuccess(null, runSample("run/TrainDispatch.on"));
    }

    // runs TuringMachine.on
    @Test public void runsTuringMachine() throws IOException {
        assertSuccess(null, runSample("run/TuringMachine.on"));
    }

    // runs TuringMachineLab.on
    @Test public void runsTuringMachineLab() throws IOException {
        assertSuccess(null, runSample("run/TuringMachineLab.on"));
    }

    // runs UnionFind.on
    @Test public void runsUnionFind() throws IOException {
        assertSuccess(null, runSample("run/UnionFind.on"));
    }

    // runs VendingMachine.on
    @Test public void runsVendingMachine() throws IOException {
        assertSuccess(null, runSample("run/VendingMachine.on"));
    }

    // runs VotingMethods.on
    @Test public void runsVotingMethods() throws IOException {
        assertSuccess(null, runSample("run/VotingMethods.on"));
    }

    // runs WordLadder.on
    @Test public void runsWordLadder() throws IOException {
        assertSuccess(null, runSample("run/WordLadder.on"));
    }

    // runs WordSearch.on
    @Test public void runsWordSearch() throws IOException {
        assertSuccess(null, runSample("run/WordSearch.on"));
    }

    // runs WorkoutLog.on
    @Test public void runsWorkoutLog() throws IOException {
        assertSuccess(null, runSample("run/WorkoutLog.on"));
    }

    // runs IteratedPD.on
    @Test public void runsIteratedPD() throws IOException {
        assertSuccess(null, runSample("run/IteratedPD.on"));
    }

    // runs SimplexLP.on
    @Test public void runsSimplexLP() throws IOException {
        assertSuccess(null, runSample("run/SimplexLP.on"));
    }
}
