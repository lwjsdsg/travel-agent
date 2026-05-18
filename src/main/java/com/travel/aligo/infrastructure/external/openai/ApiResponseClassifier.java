package com.travel.aligo.infrastructure.external.openai;

public final class ApiResponseClassifier {

    private ApiResponseClassifier() {
    }

    public static boolean isRetryableStatus(int code) {
        return code == 429 || (code >= 500 && code <= 599);
    }
}
