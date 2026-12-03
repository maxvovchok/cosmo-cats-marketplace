package com.cosmocats.marketplace.web.exception;

import java.net.URI;
import lombok.experimental.UtilityClass;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/** Builds RFC 9457 problem details with the marketplace error types. */
@UtilityClass
public class ProblemFactory {

    public static final String TYPE_BASE = "https://cosmo-cats.market/errors/";

    public static ProblemDetail problem(HttpStatus status, String type, String title, String detail, String instance) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(TYPE_BASE + type));
        problem.setTitle(title);
        if (instance != null) {
            problem.setInstance(URI.create(instance));
        }
        return problem;
    }
}
