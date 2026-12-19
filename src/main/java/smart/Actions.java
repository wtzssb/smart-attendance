package smart;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.DataFormatter;
import java.time.*;
import java.util.*;
import static smart.Users.Person;
import static smart.TimeRules.*;
import static smart.Reports.*;

@Service @Transactional(rollbackFor=Exception.class,isolation=Isolation.READ_COMMITTED)
public class Actions {
 private final JdbcTemplate db;private final Users users;private final Reports reports;
 public Actions(JdbcTemplate j,Users u,Reports r){db=j;users=u;reports=r;}
 static void check(boolean ok,String msg){if(!ok)throw new IllegalArgumentException(msg);}
 static String need(Map<String,String> q,String k){
  String v=q.getOrDefault(k,"").strip();check(!v.isBlank(),"请完整填写表单");return v;
 }
 static int id(Map<String,String> q){return Integer.parseInt(need(q,"id"));}
 int count(String sql,Object...args){return db.queryForObject(sql,Integer.class,args);}
 public Person login(String account,String password,boolean match){
  check(match,"验证码错误或已过期");
  var rows=db.queryForList("select id,pwd from sys_user where account=? and active=1",account);
  check(rows.size()==1&&Passwords.matches(password,rows.get(0).get("pwd").toString()),"账号、密码错误或账号已停用");
  return reports.current((int)rows.get(0).get("id"));
 }
 void lock(int uid){db.queryForObject("select id from sys_user where id=? for update",Integer.class,uid);}
 void punch(int uid,LocalDateTime at,boolean in,boolean correcting){
  var day=at.toLocalDate();var t=at.toLocalTime().withNano(0);
  if(in){
   if(correcting){
    check(count("select count(*) from attendance_record where uid=? and day_at=? and tout<=?",uid,day,t)==0,"签到应早于签退");
    db.update("insert into attendance_record(uid,day_at,tin) values(?,?,?) on duplicate key update tin=values(tin)",uid,day,t);
   }else{
    check(count("select count(*) from attendance_record where uid=? and day_at=? and tin is not null",uid,day)==0,"今天已签到");
    db.update("insert into attendance_record(uid,day_at,tin) values(?,?,?) on duplicate key update tin=values(tin)",uid,day,t);
   }
  }else{
   check(db.update("update attendance_record set tout=? where uid=? and day_at=? and tin<?"+(correcting?"":" and tout is null"),t,uid,day,t)==1,"请先签到，签退需晚于签到且不可重复");
  }
 }
 Integer upload(Person me,MultipartFile file,boolean avatar)throws Exception{
  if(file==null||file.isEmpty())return null;
  String name=Objects.requireNonNull(file.getOriginalFilename()).toLowerCase(Locale.ROOT);
  check(name.matches("[一-龥a-z0-9 _()-]{1,80}[.](png|jpe?g|pdf)")&&file.getSize()<=2097152,"文件名不合法或超过 2 MB");
  byte[] bytes=file.getBytes();var head=HexFormat.of().formatHex(bytes,0,Math.min(8,bytes.length));
  String mime=head.startsWith("89504e470d0a1a0a")&&name.endsWith(".png")?"image/png":head.startsWith("ffd8ff")&&name.matches(".*[.]jpe?g")?"image/jpeg":!avatar&&head.startsWith("255044462d")&&name.endsWith(".pdf")?"application/pdf":"";
  check(!mime.isEmpty(),"文件格式与内容不匹配");
  db.update("insert into file_attachment(owner,mime,payload) values(?,?,?)",me.id(),mime,bytes);
  return count("select last_insert_id()");
 }
 int duration(LocalDateTime a,LocalDateTime b){
  check(b.isAfter(a)&&a.plusDays(62).isAfter(b),"结束须晚于开始，单次小于 62 天");
  int total=0;var rules=reports.shifts();
  for(LocalDate day=a.toLocalDate();!day.isAfter(b.toLocalDate());day=day.plusDays(1)){
   var r=shift(rules,day);
   if(!r.working(day)||count("select count(*) from holiday_calendar where day_at=?",day)>0)continue;
   total+=r.minutes(day.equals(a.toLocalDate())?Math.max(r.start(),minute(a.toLocalTime())):r.start(),day.equals(b.toLocalDate())?Math.min(r.end(),minute(b.toLocalTime())):r.end());
  }return total;
 }
 void apply(Person me,Map<String,String> q,MultipartFile file)throws Exception{
  var kind=need(q,"kind");var a=parse(need(q,"begin"));var b=a;
  check(Set.of("事假","病假","年假","其他","补签到","补签退").contains(kind),"未知类型");
  check(count("select count(*) from sys_user where id=? and since_day<=?",me.id(),a.toLocalDate())==1,"不得早于入职日期");
  if(kind.startsWith("补")){
   check(!a.isAfter(LocalDateTime.now()),"不能补未来时间");
   check(count("select count(*) from requests where uid=? and kind=? and date(begin_at)=? and state in ('已通过','待审批')",me.id(),kind,a.toLocalDate())==0,"该日同类补卡已存在");
  }else{
   b=parse(need(q,"finish"));check(duration(a,b)>0,"申请区间未覆盖工作时间");
   check(count("select count(*) from requests where uid=? and kind not like '补%' and state in ('待审批','已通过') and begin_at<? and finish_at>?",me.id(),b,a)==0,"请假时间重复");
  }
  db.update("insert into requests(uid,kind,begin_at,finish_at,reason,proof) values(?,?,?,?,?,?)",me.id(),kind,a,b,need(q,"reason"),upload(me,file,false));
 }
 void decide(Person me,Map<String,String> q){
  int id=id(q);String state=need(q,"state");
  var row=db.queryForMap("select r.*,u.dept,u.rid from requests r join sys_user u on u.id=r.uid where r.id=? for update",id);
  int uid=(int)row.get("uid");String before=null;
  check("待审批".equals(row.get("state")),"申请已处理");
  if(state.equals("已撤销")){if(uid!=me.id())throw new SecurityException();}
  else{
   if(uid==me.id()||!(me.rid()==1||me.rid()==2&&(int)row.get("dept")==me.dept()&&(int)row.get("rid")==3))throw new SecurityException();
   check(Set.of("已通过","已驳回").contains(state),"决定无效");
   need(q,"memo");
   String kind=row.get("kind").toString();
   if(state.equals("已通过")&&kind.startsWith("补")){
    var time=parse(row.get("begin_at"));
    var old=db.queryForList("select tin,tout from attendance_record where uid=? and day_at=? for update",uid,time.toLocalDate());
    before=old.isEmpty()?"无记录":old.get(0).toString();punch(uid,time,kind.equals("补签到"),true);
   }
  }
  check(db.update("update requests set state=? where id=? and state='待审批'",state,id)==1,"申请已处理");
  db.update("insert into approval_record(req,uid,decision,memo,original) values(?,?,?,?,?)",id,me.id(),state,q.get("memo"),before);
 }
 public String change(Person me,String action,Map<String,String> q,MultipartFile file)throws Exception{
  if(!action.equals("decide"))lock(me.id());
  switch(action){
   case "in","out" -> punch(me.id(),LocalDateTime.now(),action.equals("in"),false);
   case "apply" -> apply(me,q,file);
   case "decide" -> decide(me,q);
   case "profile" -> {
    var v=new HashMap<String,Object>();v.put("id",me.id());v.put("phone",q.getOrDefault("phone",""));v.put("avatar",upload(me,file,true));
    if(!q.getOrDefault("password","").isBlank()){
     check(Passwords.matches(need(q,"old"),db.queryForObject("select pwd from sys_user where id=?",String.class,me.id())),"原密码错误");
     v.put("pwd",Passwords.hash(need(q,"password")));
    }users.edit(v);
   }
   case "flag" -> {
    if(me.rid()==3||reports.people(me,Map.of("id",""+id(q))).isEmpty())throw new SecurityException();
    check(db.update("update attendance_record set flag=? where uid=? and day_at=?",q.get("flag"),id(q),LocalDate.parse(need(q,"day")))==1,"当日无打卡记录");
   }
   default -> {if(me.rid()!=1)throw new SecurityException();admin(me,action,q,file);}
  }return "已保存";
 }
 void add(String account,String name,int dept,int role,String password){
  check(account.matches("[A-Za-z0-9_]{3,32}")&&!name.isBlank(),"账号须为 3 至 32 位字母、数字或下划线");
  users.add(Map.of("account",account,"name",name,"dept",dept,"rid",role,"pwd",Passwords.hash(password)));
 }
 void admin(Person me,String action,Map<String,String> q,MultipartFile file)throws Exception{
  switch(action){
   case "add" -> add(need(q,"account"),need(q,"name"),Integer.parseInt(need(q,"dept")),Integer.parseInt(need(q,"rid")),need(q,"password"));
   case "edit" -> {
    check(id(q)!=me.id(),"不能修改自己的管理权限");
    users.edit(Map.of("id",id(q),"name",need(q,"name"),"dept",need(q,"dept"),"rid",need(q,"rid"),"active",need(q,"active")));
   }
   case "reset" -> users.edit(Map.of("id",id(q),"pwd",Passwords.hash(need(q,"password"))));
   case "department" -> {
    if(q.getOrDefault("id","").isBlank())db.update("insert into sys_department(name) values(?)",need(q,"name"));
    else db.update("update sys_department set name=? where id=?",need(q,"name"),id(q));
   }
   case "removeDept" -> check(users.removeEmpty(id(q))==1,"请先移走全部成员");
   case "exportRole" -> db.update("update sys_role set can_export=? where id=2",need(q,"value"));
   case "notice" -> {
    var title=need(q,"title");var body=need(q,"body");var pin=need(q,"pinned");
    if(q.getOrDefault("id","").isBlank())db.update("insert into sys_notice(title,body,pinned) values(?,?,?)",title,body,pin);
    else db.update("update sys_notice set title=?,body=?,pinned=? where id=?",title,body,pin,id(q));
   }
   case "deleteNotice" -> db.update("delete from sys_notice where id=?",id(q));
   case "holiday","removeHoliday" -> {
    var d=LocalDate.parse(need(q,"day"));check(d.isAfter(LocalDate.now()),"只能调整未来日期");
    if(action.equals("holiday"))db.update("insert into holiday_calendar(day_at,name) values(?,?)",d,need(q,"name"));
    else db.update("delete from holiday_calendar where day_at=?",d);
   }
   case "rule" -> {
    LocalDate d=LocalDate.now().plusDays(1);String week=need(q,"week");
    int g=Integer.parseInt(need(q,"grace"));int a=minute(need(q,"start")),b=minute(need(q,"end")),l=minute(need(q,"lunch")),r=minute(need(q,"resume")),c=minute(need(q,"cutoff"));
    check(a<l&&l<r&&r<b&&b<=c&&g>=0&&g<=120&&week.matches("[1-7]{1,7}"),"请检查时间顺序、宽限和工作日");
    db.update("insert into attendance_rule(effective,start_at,end_at,lunch,resume_at,grace,weekdays,absence) values(?,?,?,?,?,?,?,?) on duplicate key update start_at=values(start_at),end_at=values(end_at),lunch=values(lunch),resume_at=values(resume_at),grace=values(grace),weekdays=values(weekdays),absence=values(absence)",d,q.get("start"),q.get("end"),q.get("lunch"),q.get("resume"),g,week,q.get("cutoff"));
   }
   case "import" -> {
    check(file!=null&&file.getOriginalFilename().toLowerCase().endsWith(".xlsx"),"请选择 xlsx");
    try(var book=new XSSFWorkbook(file.getInputStream())){
     var sheet=book.getSheetAt(0);var fmt=new DataFormatter();
     check(sheet.getLastRowNum()>=1&&sheet.getLastRowNum()<=100,"每批 1 至 100 人");
     for(int i=1;i<=sheet.getLastRowNum();i++){
      var row=sheet.getRow(i);check(row!=null,"存在空行");
      add(fmt.formatCellValue(row.getCell(0)),fmt.formatCellValue(row.getCell(1)),Integer.parseInt(fmt.formatCellValue(row.getCell(2))),3,need(q,"password"));
     }
    }
   }
   default -> throw new IllegalArgumentException("未知操作");
  }
 }
}
