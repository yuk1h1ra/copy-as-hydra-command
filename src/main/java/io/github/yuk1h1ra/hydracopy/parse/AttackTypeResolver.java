package io.github.yuk1h1ra.hydracopy.parse;

public final class AttackTypeResolver {

    public enum AttackType {
        HTTP_GET_BASIC,
        HTTP_POST_FORM,
        HTTP_GET_FORM,
        UNSUPPORTED;

        public String serviceName(boolean secure) {
            String prefix = secure ? "https" : "http";
            switch (this) {
                case HTTP_GET_BASIC:
                    return prefix + "-get";
                case HTTP_POST_FORM:
                    return prefix + "-post-form";
                case HTTP_GET_FORM:
                    return prefix + "-get-form";
                case UNSUPPORTED:
                default:
                    // Default to post-form so the user can adjust in UI.
                    return prefix + "-post-form";
            }
        }
    }

    private AttackTypeResolver() {}

    public static AttackType resolve(ParsedRequest request) {
        if (request.basicAuth().isPresent()) {
            return AttackType.HTTP_GET_BASIC;
        }
        String method = request.method() == null ? "" : request.method().toUpperCase();
        if (method.equals("POST") && request.isFormUrlEncoded() && !request.bodyParams().isEmpty()) {
            return AttackType.HTTP_POST_FORM;
        }
        if (method.equals("GET") && hasCredentialLikeParam(request.queryParams())) {
            return AttackType.HTTP_GET_FORM;
        }
        return AttackType.UNSUPPORTED;
    }

    private static boolean hasCredentialLikeParam(java.util.List<ParsedRequest.NameValue> params) {
        String user = FieldHeuristics.guessUserField(params);
        String pass = FieldHeuristics.guessPasswordField(params);
        return user != null && pass != null;
    }
}
