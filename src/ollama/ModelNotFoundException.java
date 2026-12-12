package ollama;

/*
* AUTHOR: MARCIANO MATTIA FELICE
* DATE: 12/12/2026
* CLASS: 5Ei
*
* this class is used to create a new custom exception to throw when
* a specific ollama model is not available
*
* the new class uses inheritance to be treated as an exception, it in fact
* extends the basic exception properties
*
*
* */

public class ModelNotFoundException extends Exception {
    public ModelNotFoundException() {
        super("Requested model is not available, please change selected model and retry");
    }
}