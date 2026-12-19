package smart;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.web.servlet.support.AbstractAnnotationConfigDispatcherServletInitializer;

public class Boot extends AbstractAnnotationConfigDispatcherServletInitializer {
 protected Class<?>[] getRootConfigClasses(){return null;}
 protected Class<?>[] getServletConfigClasses(){return new Class[]{Config.class};}
 protected String[] getServletMappings(){return new String[]{"/"};}
 protected void customizeRegistration(ServletRegistration.Dynamic r){
  r.setMultipartConfig(new MultipartConfigElement("",2097152,3145728,0));
 }
 public void onStartup(ServletContext c)throws ServletException{
  c.addListener(new Presence());c.setSessionTimeout(30);c.setSessionTrackingModes(Set.of(SessionTrackingMode.COOKIE));
  c.addServlet("captcha",new Captcha()).addMapping("/captcha");
  c.addFilter("auth",new Auth()).addMappingForUrlPatterns(EnumSet.of(DispatcherType.REQUEST),false,"/*");
  super.onStartup(c);
 }
}
class Presence implements ServletContextListener,HttpSessionListener {
 static final AtomicInteger live=new AtomicInteger();
 public void contextInitialized(ServletContextEvent e){e.getServletContext().log("考勤应用启动");}
 public void contextDestroyed(ServletContextEvent e){e.getServletContext().log("考勤应用关闭");}
 public void sessionCreated(HttpSessionEvent e){live.incrementAndGet();}
 public void sessionDestroyed(HttpSessionEvent e){live.decrementAndGet();}
}
class Auth extends HttpFilter {
 protected void doFilter(HttpServletRequest q,HttpServletResponse p,FilterChain next)throws IOException,ServletException{
  q.setCharacterEncoding("UTF-8");p.setCharacterEncoding("UTF-8");
  p.setHeader("X-Content-Type-Options","nosniff");p.setHeader("X-Frame-Options","DENY");
  String path=q.getRequestURI();
  if(path.startsWith("/static/")||path.startsWith("/webjars/")){next.doFilter(q,p);return;}
  p.setHeader("Cache-Control","no-store");
  var s=q.getSession();
  if(s.getAttribute("token")==null)s.setAttribute("token",UUID.randomUUID().toString());
  if("POST".equals(q.getMethod())&&!s.getAttribute("token").equals(q.getHeader("X-CSRF"))){
   p.sendError(403);return;
  }
  if(!Set.of("/login","/captcha").contains(path)&&s.getAttribute("uid")==null){
   if(path.startsWith("/api/"))p.sendError(401);else p.sendRedirect("/login");return;
  }
  next.doFilter(q,p);
 }
}
class Gate implements org.springframework.web.servlet.HandlerInterceptor {
 public boolean preHandle(HttpServletRequest q,HttpServletResponse p,Object h){
  if(q.getRequestURI().startsWith("/api/admin/")&&!Integer.valueOf(1).equals(q.getSession().getAttribute("rid")))throw new SecurityException();
  return true;
 }
}
