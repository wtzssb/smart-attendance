package smart;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.*;
import java.util.*;
import static smart.TimeRules.*;
import static smart.Users.Person;

@Service
public class Reports {
 final Users users;final JdbcTemplate db;
 public Reports(Users u,JdbcTemplate j){users=u;db=j;}
 public Person current(int id){
  var list=users.people(Map.of("id",id));
  if(list.isEmpty()||list.get(0).active()!=1)throw new SecurityException();return list.get(0);
 }
 public List<Person> people(Person me,Map<String,String> q){
  var f=new HashMap<String,Object>();
  for(String k:List.of("name","dept","id","byDept","a","b"))if(!q.getOrDefault(k,"").isBlank())f.put(k,q.get(k));
  if(!f.containsKey("b"))f.remove("a");
  if(me.rid()==2)f.put("dept",me.dept());
  if(me.rid()==3||"1".equals(q.get("mine")))f.put("id",me.id());
  return users.people(f);
 }
 List<Shift> shifts(){
  return db.query("select * from attendance_rule order by effective desc",(rs,i)->new Shift(rs.getDate("effective").toLocalDate(),minute(rs.getTime("start_at")),minute(rs.getTime("end_at")),minute(rs.getTime("lunch")),minute(rs.getTime("resume_at")),rs.getInt("grace"),rs.getString("weekdays"),minute(rs.getTime("absence"))));
 }
 static Shift shift(List<Shift> list,LocalDate d){return list.stream().filter(v->!v.day().isAfter(d)).findFirst().orElseThrow();}
 public record Row(int uid,String name,String department,String day,String tin,String tout,String status,int minutes,boolean expected,boolean present,boolean late,boolean early,int leave,String flag){}
 public List<Row> rows(Person me,Map<String,String> q){
  LocalDateTime now=LocalDateTime.now();LocalDate today=now.toLocalDate();
  LocalDate a=LocalDate.parse(q.getOrDefault("a",today.minusDays(6).toString())),b=LocalDate.parse(q.getOrDefault("b",today.toString()));
  if(a.isAfter(b)||a.plusDays(366).isBefore(b))throw new IllegalArgumentException("查询范围应为 1 至 367 天");
  if(b.isAfter(today))b=today;
  var people=people(me,q);List<Row> rows=new ArrayList<>();if(people.isEmpty())return rows;
  var rules=shifts();var holidays=new HashSet<>(db.queryForList("select day_at from holiday_calendar",LocalDate.class));
  Map<String,Map<String,Object>> facts=new HashMap<>();
  for(var m:users.punches(people.stream().map(Person::id).toList(),a.toString(),b.toString()))facts.put(m.get("uid")+"_"+m.get("dy"),m);
  var dates=new HashMap<Integer,LocalDate[]>();
  for(var m:db.queryForList("select id,since_day,until_day from sys_user"))dates.put((int)m.get("id"),new LocalDate[]{LocalDate.parse(m.get("since_day").toString()),m.get("until_day")==null?LocalDate.MAX:LocalDate.parse(m.get("until_day").toString())});
  var leave=new HashMap<String,List<int[]>>();
  for(var m:db.queryForList("select uid,begin_at,finish_at from requests where state='已通过' and kind not like '补%' and begin_at<? and finish_at>=?",b.plusDays(1),a)){
   LocalDateTime x=parse(m.get("begin_at")),y=parse(m.get("finish_at"));
   for(LocalDate d=x.toLocalDate();!d.isAfter(y.toLocalDate());d=d.plusDays(1))
    leave.computeIfAbsent(m.get("uid")+"_"+d,k->new ArrayList<>()).add(new int[]{d.equals(x.toLocalDate())?minute(x.toLocalTime()):0,d.equals(y.toLocalDate())?minute(y.toLocalTime()):1440});
  }
  for(LocalDate day=b;!day.isBefore(a);day=day.minusDays(1)){
   var rule=shift(rules,day);
   for(var p:people){
    var span=dates.get(p.id());if(day.isBefore(span[0])||!day.isBefore(span[1]))continue;
    String key=p.id()+"_"+day;var m=facts.getOrDefault(key,Map.of());
    String ti=(String)m.get("ti"),ot=(String)m.get("ot");
    var x=evaluate(rule,day,now,holidays.contains(day),ti,ot,leave.getOrDefault(key,List.of()));
    if(!x.status().contains(q.getOrDefault("status","")))continue;
    rows.add(new Row(p.id(),p.name(),p.department(),day.toString(),ti,ot,x.status(),x.minutes(),x.expected(),x.present(),x.late(),x.early(),x.leave(),(String)m.get("flag")));
   }
  }
  return rows;
 }
 static LocalDateTime parse(Object o){return LocalDateTime.parse(o.toString().replace(' ','T'));}
}
