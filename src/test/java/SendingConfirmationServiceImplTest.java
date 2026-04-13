import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import services.*;

import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class SendingConfirmationServiceImplTest {
    static SendingConfirmationService confirmationService;
    static String suffix = "";

    @BeforeAll
    static void init() {
        confirmationService = new SendingConfirmationServiceImpl();
    }

    @Test
    public void newApi_sendMaxProbabilityTest() {
        suffix = "New";

        boolean consensus = new TransactionModel()
                .loadModelsFrom("src/test/resources/result_back.json")
                .withSender(new SenderServiceImpl())
                .withModel(new ChoiceFunction.MaxProbability())
                .run();

        suffix = "";
        assertTrue(consensus);
    }

    @Test
    public void sendMaxProbabilityTest() {
        boolean consensusReached = confirmationService.sendForConfirmationMaxProbability(
                new SenderServiceImpl(),
                "src/test/resources/result_back.json"
        );

        assertTrue(consensusReached);
    }

    static class SenderServiceImpl implements SenderService {
        @Override
        public int getReply(String orgName, int transactionId) {
            return switch (orgName) {
                case "o1" -> getBit(0.99D);
                case "o2" -> getBit(0.98D);
                case "o3" -> getBit(0.97D);
                case "o4" -> getBit(0.96D);
                default -> throw new IllegalArgumentException("Invalid orgName: " + orgName);
            };
        }

        private static int getBit(double probability) {
            return ThreadLocalRandom.current().nextDouble() < probability ? 1 : 0;
        }

        @Override
        public int getMaxRequestNum() {
            return 10;
        }

        @Override
        public int getMaxRequestTotalNum() {
            return 50;
        }

        @Override
        public long getTimeoutSec() {
            return 0;
        }

        @Override
        public long getWaitingTimeSec() {
            return 0;
        }

        @Override
        public String getLogPath() {
            return "src/test/resources/runTest" + suffix + ".log";
        }
    }
}
