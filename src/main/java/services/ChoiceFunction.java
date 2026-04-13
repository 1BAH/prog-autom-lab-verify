package services;

import repositories.model.ModelCheckResult;
import repositories.model.ModelCheckerResultWrapper;

import static java.util.Comparator.comparing;

public sealed interface ChoiceFunction {
    ModelCheckResult choose(ModelCheckerResultWrapper models);

    final class ByParams implements ChoiceFunction {
        double probability;
        double expectedMessages;

        public ByParams(double probability, double expectedMessages) {
            this.probability = probability;
            this.expectedMessages = expectedMessages;
        }

        @Override
        public ModelCheckResult choose(ModelCheckerResultWrapper models) {
            return models.getModelCheckResultList().stream()
                    .filter(
                            r -> r.getProbability() == probability && r.getExpectedMessages() == expectedMessages
                    )
                    .findAny()
                    .orElseThrow();
        }
    }

    final class ById implements ChoiceFunction {
        int modelId;

        public ById(int modelId) {
            this.modelId = modelId;
        }

        @Override
        public ModelCheckResult choose(ModelCheckerResultWrapper models) {
            return models.getModelCheckResultList().stream()
                    .filter(r -> r.getId() == modelId)
                    .findAny()
                    .orElseThrow();
        }
    }

    final class MinMessages implements ChoiceFunction {
        @Override
        public ModelCheckResult choose(ModelCheckerResultWrapper models) {
            return models.getModelCheckResultList().stream()
                    .min(
                            comparing(ModelCheckResult::getExpectedMessages)
                            .thenComparing(
                                    comparing(ModelCheckResult::getProbability).reversed()
                            )
                    )
                    .orElseThrow();
        }
    }

    final class MaxProbability implements ChoiceFunction {
        @Override
        public ModelCheckResult choose(ModelCheckerResultWrapper models) {
            return models.getModelCheckResultList().stream()
                    .max(
                            comparing(ModelCheckResult::getProbability)
                            .thenComparing(
                                    comparing(ModelCheckResult::getExpectedMessages).reversed()
                            )
                    )
                    .orElseThrow();
        }
    }
}


