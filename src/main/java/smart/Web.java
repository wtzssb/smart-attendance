package smart;
import jakarta.servlet.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.time.*;
import java.util.*;
import java.io.*;
import static smart.Users.Person;
import static smart.Reports.parse;

@Controller @RequestMapping("/")
public class Web {
 private final Reports reports;private final Actions actions;private final JdbcTemplate db;
 public Web(Reports r,Actions a,JdbcTemplate j){reports=r;actions=a;db=j;}
 Person me(HttpSession s){return reports.current((int)s.getAttribute("uid"));}
 @GetMapping("login") String loginPage(){return "login";}
 public static class Login {
  public String account,password,code;
  public void setAccount(String v){account=v;}public void setPassword(String v){password=v;}public void setCode(String v){code=v;}
 }
 static Object ok(Object data){return Map.of("ok",true,"data",data);}
 @PostMapping("login") @ResponseBody Object login(@ModelAttribute Login form,HttpServletRequest req,HttpServletResponse resp,HttpSession s){
  String code=(String)s.getAttribute("code");s.removeAttribute("code");
  var p=actions.login(form.account,form.password,code!=null&&code.equals(form.code)&&(long)s.getAttribute("expiry")>System.currentTimeMillis());
  req.changeSessionId();s.setAttribute("uid",p.id());s.setAttribute("account",p.account());s.setAttribute("rid",p.rid());
  var c=new Cookie("remember",p.account());c.setPath("/");c.setHttpOnly(true);c.setMaxAge(req.getParameter("remember")!=null?2592000:0);resp.addCookie(c);
  return ok("/");
 }
 @PostMapping("logout") @ResponseBody Object logout(HttpSession s){s.invalidate();return ok("/login");}
 @GetMapping("") String home(HttpSession s,Model m){
  var p=me(s);m.addAttribute("role",p.rid());m.addAttribute("who",p.name());
  String today=LocalDate.now().toString();
  m.addAttribute("recent",reports.rows(p,Map.of("a",today,"b",today)).stream().filter(x->x.tin()!=null).sorted(Comparator.comparing(Reports.Row::tin).reversed()).limit(5).map(x->Map.of("name",x.name(),"time",x.tin(),"status",x.status())).toList());
  return "home";
 }
 List<Map<String,Object>> requests(Person p){
  String sql="select r.id,r.uid,u.name,u.rid,d.name department,r.kind,cast(r.begin_at as char) begin_at,cast(r.finish_at as char) finish_at,r.reason,r.proof,r.state,a.memo,a.original,v.name reviewer,cast(a.created as char) decided from requests r join sys_user u on u.id=r.uid join sys_department d on d.id=u.dept left join approval_record a on a.req=r.id left join sys_user v on a.uid=v.id ";
  String order=" order by (r.state='待审批') desc,r.id desc";
  return switch(p.rid()){
   case 1->db.queryForList(sql+order);
   case 2->db.queryForList(sql+"where u.dept=? and (u.rid=3 or u.id=?)"+order,p.dept(),p.id());
   default->db.queryForList(sql+"where u.id=?"+order,p.id());
  };
 }
 @GetMapping("api/{type}") @ResponseBody Object read(@PathVariable String type,@RequestParam Map<String,String> q,HttpSession s){
  Person p=me(s);
  return ok(switch(type){
   case "info" -> Map.of("me",p,"now",LocalDateTime.now().withNano(0).toString(),"sessions",Presence.live.get(),"departments",db.queryForList("select d.id,d.name,count(u.id) total,group_concat(if(u.rid=2 and u.active=1,u.name,null)) leader from sys_department d left join sys_user u on u.dept=d.id "+(p.rid()==1?"":"where d.id="+p.dept())+" group by d.id order by d.id"),"notices",db.queryForList("select id,title,body,pinned,cast(created as char) created from sys_notice order by pinned desc,id desc"),"rules",db.queryForList("select id,cast(effective as char) effective,cast(start_at as char) start_at,cast(end_at as char) end_at,cast(lunch as char) lunch,cast(resume_at as char) resume_at,grace,weekdays,cast(absence as char) absence from attendance_rule order by effective desc"),"holidays",db.queryForList("select cast(day_at as char) day_at,name from holiday_calendar order by day_at"),"export",db.queryForObject("select can_export from sys_role where id=2",Integer.class));
   case "rows" -> reports.rows(p,q);
   case "people" -> reports.people(p,q);
   case "requests" -> requests(p);
   case "duration" -> actions.duration(parse(q.get("begin")),parse(q.get("finish")));
   case "logs" -> {if(p.rid()!=1)throw new SecurityException();yield db.queryForList("select actor,action_name,outcome,cost,cast(created as char) created from operation_log order by id desc limit 500");}
   default -> throw new IllegalArgumentException("未知查询");
  });
 }
 @PostMapping({"api/{action}","api/admin/{action}"}) @ResponseBody Object change(@PathVariable String action,@RequestParam Map<String,String> q,@RequestParam(required=false) MultipartFile file,HttpSession s)throws Exception{
  return ok(actions.change(me(s),action,q,file));
 }
 @GetMapping("file/{id}") ResponseEntity<byte[]> file(@PathVariable int id,HttpSession s){
  var p=me(s);
  var m=db.queryForMap("select f.*,u.dept,u.rid,u.avatar from file_attachment f join sys_user u on f.owner=u.id where f.id=?",id);
  if(p.id()!=(int)m.get("owner")&&p.rid()!=1&&!(p.rid()==2&&p.dept()==(int)m.get("dept")&&(int)m.get("rid")==3))throw new SecurityException();
  String mime=m.get("mime").toString();
  return ResponseEntity.ok().header("Content-Disposition",Objects.equals(id,m.get("avatar"))?"inline":"attachment; filename=proof."+mime.split("/")[1]).contentType(MediaType.parseMediaType(mime)).body((byte[])m.get("payload"));
 }
 @GetMapping("excel/{type}") ResponseEntity<byte[]> excel(@PathVariable String type,@RequestParam Map<String,String> q,HttpSession s)throws Exception{
  var p=me(s);if(p.canExport()==0||p.rid()==3)throw new SecurityException();
  List<Object[]> data=new ArrayList<>();
  if(type.equals("people")){
   data.add(new Object[]{"账号","姓名","部门编号","部门","角色编号","在职"});
   for(var u:reports.people(p,q))data.add(new Object[]{u.account(),u.name(),u.dept(),u.department(),u.rid(),u.active()});
  }else{
   data.add(new Object[]{"日期","姓名","部门","签到","签退","状态","工时(分)","请假(分)","应到","实到","异常说明"});
   for(var row:reports.rows(p,q))data.add(new Object[]{row.day(),row.name(),row.department(),row.tin(),row.tout(),row.status(),row.minutes(),row.leave(),row.expected()?1:0,row.present()?1:0,row.flag()});
  }
  try(var book=new XSSFWorkbook();var out=new ByteArrayOutputStream()){
   var sheet=book.createSheet("智慧考勤");sheet.createFreezePane(0,1);sheet.setDefaultColumnWidth(20);
   int n=0;for(var cells:data){var row=sheet.createRow(n++);int i=0;for(Object val:cells){var cell=row.createCell(i++);if(val instanceof Number num)cell.setCellValue(num.doubleValue());else cell.setCellValue(Objects.toString(val,""));}}
   book.write(out);return ResponseEntity.ok().header("Content-Disposition","attachment; filename="+type+".xlsx").contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")).body(out.toByteArray());
  }
 }
}
@RestControllerAdvice
class Errors {
 @ExceptionHandler(Exception.class) ResponseEntity<?> error(Exception e){
  boolean forbidden=e instanceof SecurityException;
  String msg=forbidden?"无权执行该操作":e instanceof org.springframework.dao.DuplicateKeyException?"数据已存在，请勿重复提交":e instanceof IllegalArgumentException&&e.getClass()==IllegalArgumentException.class?e.getMessage():"请核对输入格式、文件与关联数据";
  if(!forbidden&&!(e instanceof IllegalArgumentException))e.printStackTrace();
  return ResponseEntity.status(forbidden?403:400).body(Map.of("ok",false,"message",msg));
 }
}
