package services;

import repositories.model.ModelCheckResult;

import java.io.IOException;
import java.util.*;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;
import java.util.stream.IntStream;

public class SendModel {
    Logger logger = Logger.getLogger("SchedulerLogNew");
    FileHandler fh;

    SenderService sender;
    ModelCheckResult model;
    List<String> cashedOrganizations;

    int[] responses;
    Set<int[]> backwards;
    Set<int[]> specs;
    Map<String, Integer> numberOfRequestsPerOrganization = new HashMap<>();
    int messagesCnt;

    SendModel(ModelCheckResult model, SenderService sender, List<String> cashedOrganizations, Set<int[]> specs) {
        this.model = model;
        this.cashedOrganizations = cashedOrganizations;
        this.sender = sender;
        this.specs = specs;
    }

    void prepare() throws IOException {
        // Logging
        fh = new FileHandler(sender.getLogPath());
        logger.addHandler(fh);
        logger.setUseParentHandlers(false);
        SimpleFormatter formatter = new SimpleFormatter();
        fh.setFormatter(formatter);

        // Init model
        responses = IntStream.generate(() -> -1)
                        .limit(cashedOrganizations.size())
                        .toArray();
        backwards = model.getBackwardTransitions();
        cashedOrganizations.forEach(org -> numberOfRequestsPerOrganization.put(org, 0));
        messagesCnt = 0;
    }

    public boolean run() throws IOException {
        prepare();
        return run(this.cashedOrganizations, 0);
    }

    private boolean run(List<String> organizations, int responseIdx) {
        String orgToSend = organizations.getFirst();
        int requestsNumToOrg = numberOfRequestsPerOrganization.get(orgToSend);

        numberOfRequestsPerOrganization.put(orgToSend, requestsNumToOrg + 1);
        int reply = sender.getReply(orgToSend, 0);
        logger.info(String.format("Send for confirmation to %s finished with response %b", orgToSend, reply == 1));

        responses[responseIdx] = reply;

        Optional<int[]> specOpt = specs.stream().filter(s -> Arrays.equals(responses, s)).findAny();
        Optional<int[]> backwardsOpt = backwards.stream().filter(b -> Arrays.equals(responses, b)).findAny();

        if (backwardsOpt.isPresent()) {
            if (requestsNumToOrg >= sender.getMaxRequestNum()) {
                logger.warning(String.format("Organization %s has reached the max amount of requests. " +
                        "Remove backward transition for this organization.", orgToSend));
                backwards.remove(responses);
            }

            backwardsOpt = backwards.stream().filter(b -> Arrays.equals(responses, b)).findAny();
        }

        if (specOpt.isPresent()) {
            logger.info(String.format("Consensus is reached with %d messages", messagesCnt + 1));
            return true;
        }

        if (messagesCnt == sender.getMaxRequestTotalNum()) {
            logger.warning("Max number of messages was sent. Consensus is not reached.");
            return false;
        }

        messagesCnt++;

        if (backwardsOpt.isPresent() && reply != 1) {
            responses = IntStream.generate(() -> -1)
                            .limit(cashedOrganizations.size())
                            .toArray();

            logger.info(String.format("Make backward transition from organization %s", orgToSend));
            return run(this.cashedOrganizations, 0);
        }

        if (IntStream.of(responses).noneMatch(x -> x == -1)) {
            // reached the end of the tree
            return false;
        }

        organizations.remove(orgToSend);

        return run(organizations, responseIdx + 1);
    }
}
