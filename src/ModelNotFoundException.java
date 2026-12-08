public class ModelNotFoundException extends Exception {
    public ModelNotFoundException() {
        super("Requested model is not available, please change selected model and retry");
    }
}