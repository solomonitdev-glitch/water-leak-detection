package ke.solomon.waterleak.api;

import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;
import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import tools.jackson.databind.ObjectMapper;

@RestControllerAdvice
public class Problems {
    public static Map<String,Object> body(int status,String detail,String requestId){
        return Values.map("type","about:blank","title",HttpStatus.valueOf(status).getReasonPhrase(),
            "status",status,"detail",detail,"requestId",requestId,"fieldErrors",List.of());
    }
    public static void send(HttpServletResponse res,int status,String detail) throws IOException {
        res.setStatus(status);res.setContentType("application/problem+json");
        res.getWriter().write(new ObjectMapper().writeValueAsString(body(status,detail,UUID.randomUUID().toString())));
    }
    @ExceptionHandler(ApiException.class)
    ResponseEntity<?> domain(ApiException e){return response(e.status,e.getMessage());}
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<?> conflict(){return response(409,"Conflicting identity or referenced state");}
    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<?> unavailable(){return response(503,"Storage is unavailable; retry safely");}
    @ExceptionHandler({HttpMessageNotReadableException.class,IllegalArgumentException.class})
    ResponseEntity<?> bad(){return response(400,"Request does not match the contract");}
    private ResponseEntity<?> response(int status,String detail){return ResponseEntity.status(status)
        .contentType(MediaType.APPLICATION_PROBLEM_JSON).body(body(status,detail,UUID.randomUUID().toString()));}
}
