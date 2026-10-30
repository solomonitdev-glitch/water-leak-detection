package ke.solomon.waterleak;

import static org.junit.jupiter.api.Assertions.*;
import static ke.solomon.waterleak.api.Values.*;
import java.net.*;
import java.net.http.*;
import java.util.*;
import java.sql.DriverManager;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.core.env.MapPropertySource;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.core.type.TypeReference;

class BrowserIT {
    private final ObjectMapper json=new ObjectMapper();
    private final CookieManager cookies=new CookieManager(null,CookiePolicy.ACCEPT_ALL);
    private final HttpClient browser=HttpClient.newBuilder().cookieHandler(cookies).build();
    private String base;private String token;
    private Map<String,Object> object(String raw){return json.readValue(raw,new TypeReference<Map<String,Object>>(){});}
    private HttpResponse<String> call(String method,String path,Object body,boolean csrf)throws Exception{
        var b=HttpRequest.newBuilder(URI.create(base+path));if(csrf)b.header("X-CSRF-TOKEN",token);
        b.header("Content-Type","application/json");return browser.send(b.method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build(),HttpResponse.BodyHandlers.ofString());
    }
    private void csrf()throws Exception{var r=call("GET","/api/v1/auth/csrf",null,false);assertEquals(200,r.statusCode());token=(String)object(r.body()).get("token");}
    @Test void sessionsCsrfRolesAndRegistry()throws Exception{
        String url=System.getenv("MYSQL_TEST_URL"),user=System.getenv("MYSQL_TEST_USERNAME"),pass=System.getenv("MYSQL_TEST_PASSWORD");
        assertNotNull(url,"mysql-it requires MYSQL_TEST_URL");assertTrue(url.matches("jdbc:mysql://127\\.0\\.0\\.1:[0-9]+/water_leak_foundation_test(?:\\?.*)?"));
        try(var ctx=new SpringApplicationBuilder(WaterLeakApplication.class).initializers(c->c.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test",map("spring.datasource.url",url,"spring.datasource.username",user,"spring.datasource.password",pass,"server.port",0)))).run()){
            base="http://127.0.0.1:"+((WebServerApplicationContext)ctx).getWebServer().getPort();
            try(var c=DriverManager.getConnection(url,user,pass);var st=c.prepareStatement("INSERT INTO users(username,password_hash,role,enabled,created_at) VALUES(?,?,?,TRUE,UTC_TIMESTAMP(3))")){
                st.setString(1,"integration-admin");st.setString(2,new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(12).encode("isolated-test-password"));st.setString(3,"ADMIN");st.executeUpdate();
            }
            assertEquals(401,call("GET","/api/v1/auth/me",null,false).statusCode());
            assertEquals(403,call("POST","/api/v1/auth/login",map("username","integration-admin","password","isolated-test-password"),false).statusCode());
            csrf();assertEquals(200,call("POST","/api/v1/auth/login",map("username","integration-admin","password","isolated-test-password"),true).statusCode());csrf();
            var me=call("GET","/api/v1/auth/me",null,false);assertEquals(200,me.statusCode());assertFalse(me.body().contains("password"));
            var viewer=call("POST","/api/v1/admin/users",map("username","integration-viewer","password","viewer-test-password","role","VIEWER"),true);assertEquals(201,viewer.statusCode(),viewer.body());
            String viewerId=text(object(viewer.body()),"id");
            var d=call("POST","/api/v1/admin/devices",map("deviceId","integration-simulator","sectionId","1","sourceType","SIMULATOR","inletModel","synthetic","outletModel","synthetic","timeSourceValidated",true),true);
            assertEquals(201,d.statusCode(),d.body());assertTrue(d.body().contains("deviceSecret"));
            var list=call("GET","/api/v1/admin/devices",null,false);assertFalse(list.body().contains("credential_hash"));assertFalse(list.body().contains("deviceSecret"));
            @SuppressWarnings("unchecked") var device=(Map<String,Object>)object(d.body()).get("device");
            String did=text(device,"id");
            var calibration=call("POST","/api/v1/admin/calibrations",map("sensorId",device.get("inletSensorId"),"pulsesPerLitre",450,"effectiveFrom",time(java.time.Instant.now().plusSeconds(3)),"synthetic",true,"notes","Synthetic test factor"),true);
            assertEquals(201,calibration.statusCode(),calibration.body());
            assertEquals(204,call("POST","/api/v1/auth/logout",null,true).statusCode());
            csrf();assertEquals(200,call("POST","/api/v1/auth/login",map("username","integration-viewer","password","viewer-test-password"),true).statusCode());csrf();
            assertEquals(403,call("GET","/api/v1/admin/users",null,false).statusCode());
            assertEquals(403,call("POST","/api/v1/test-runs",map(),true).statusCode());
            assertEquals(401,call("POST","/api/v1/telemetry/batches",map(),true).statusCode());
            // Revocation takes effect even though the browser retains its old session cookie.
            try(var c=DriverManager.getConnection(url,user,pass);var st=c.prepareStatement("UPDATE users SET enabled=FALSE WHERE id=?")) {st.setLong(1,Long.parseLong(viewerId));st.executeUpdate();}
            assertEquals(401,call("GET","/api/v1/auth/me",null,false).statusCode());
        }
    }
}
