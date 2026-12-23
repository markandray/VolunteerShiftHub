package edu.sst.volunteershifthub.dto;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

public class StrictStringDeserializer
        extends ValueDeserializer<String> {

    @Override
    public String deserialize(
            JsonParser parser,
            DeserializationContext context) {

        if (parser.currentToken() != JsonToken.VALUE_STRING) {

            return context.reportInputMismatch(
                    String.class,
                    "Expected a JSON string");
        }

        return parser.getText();
    }
}
