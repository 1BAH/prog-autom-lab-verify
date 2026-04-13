package services;

import com.fasterxml.jackson.databind.ObjectMapper;
import repositories.model.ModelCheckerResultWrapper;

import java.io.File;
import java.io.IOException;

public class TransactionModel {
    ChoiceFunction choice;
    SenderService sender;
    String modelConfigFile;

    public TransactionModel loadModelsFrom(String filepath) {
        this.modelConfigFile = filepath;
        return this;
    }

    public TransactionModel withSender(SenderService sender) {
        this.sender = sender;
        return this;
    }

    public TransactionModel withModel(ChoiceFunction choice) {
        this.choice = choice;
        return this;
    }

    public boolean run() {
        try {
            ObjectMapper objectMapper = new ObjectMapper();
            var models = objectMapper.readValue(new File(modelConfigFile), ModelCheckerResultWrapper.class);
            var model = choice.choose(models);
            System.out.println("Running on model: " + model.getId());

            SendModel sendModel = new SendModel(model, sender, models.getOrganizations(), models.getSpecification());
            return sendModel.run();
        } catch (IOException e) {
            e.printStackTrace();
        }

        return false;
    }
}
