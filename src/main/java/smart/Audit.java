package smart;
import org.aspectj.lang.annotation.*;
import org.aspectj.lang.ProceedingJoinPoint;
import org.springframework.stereotype.*;
import org.springframework.web.context.request.*;
import java.sql.*;
import javax.sql.DataSource;

@Aspect @Component
public class Audit{
 final AuditStore store;
 public Audit(AuditStore s){store=s;}
 @Around("execution(public * smart.Actions.*(..))")
 public Object log(ProceedingJoinPoint p)throws Throwable{
  long start=System.nanoTime();String result="成功";
  var q=((ServletRequestAttributes)RequestContextHolder.currentRequestAttributes()).getRequest();
  String who=(String)q.getSession().getAttribute("account");if(who==null)who=q.getParameter("account");
  try{return p.proceed();}catch(Throwable ex){result="失败";throw ex;}
  finally{store.write(who,q.getRequestURI().replace("/api/",""),result,(System.nanoTime()-start)/1000000);}
 }
}
@Repository
class AuditStore{
 final DataSource ds;
 AuditStore(DataSource ds){this.ds=ds;}
 // 独立事务使失败操作也能留痕。
 void write(String actor,String action,String outcome,long cost){
  try(Connection c=ds.getConnection()){
   c.setAutoCommit(false);
   try(PreparedStatement s=c.prepareStatement("insert into operation_log(actor,action_name,outcome,cost) values(left(?,40),?,?,?)",Statement.RETURN_GENERATED_KEYS)){
    s.setString(1,actor);s.setString(2,action);s.setString(3,outcome);s.setLong(4,cost);s.executeUpdate();
    try(ResultSet rs=s.getGeneratedKeys()){if(!rs.next())throw new SQLException("缺少日志编号");}
    c.commit();
   }catch(SQLException e){c.rollback();throw e;}
  }catch(SQLException e){java.util.logging.Logger.getGlobal().warning(e.getMessage());}
 }
}
