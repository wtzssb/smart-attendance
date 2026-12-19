package smart;
import org.junit.Test;
import static org.junit.Assert.*;
import java.time.*;
import java.util.*;
import static smart.TimeRules.*;
public class TimeRulesTest {
 LocalDate d=LocalDate.of(2026,12,18);
 Shift r=new Shift(d,540,1080,720,780,5,"12345",1080);
 Result eval(String a,String b){return evaluate(r,d,d.atTime(19,0),false,a,b,List.of());}
 @Test public void pair1(){var v=eval("09:05:00","18:00");assertEquals("正常",v.status());assertEquals(475,v.minutes());}
 @Test public void pair2(){var v=eval("09:05:01","18:00");assertEquals("迟到",v.status());assertEquals(475,v.minutes());}
 @Test public void pair3(){var v=eval("09:00","17:59");assertEquals("早退",v.status());assertEquals(479,v.minutes());}
 @Test public void pair4(){var v=eval("09:06","17:45");assertEquals("迟到 · 早退",v.status());assertEquals(459,v.minutes());}
 @Test public void pair5(){var v=eval("09:00","18:00");assertEquals("正常",v.status());assertEquals(480,v.minutes());}
 @Test public void pair6(){var v=eval("08:30","18:30");assertEquals("正常",v.status());assertEquals(540,v.minutes());}
 @Test public void pair7(){var v=eval("11:30","12:30");assertEquals("迟到 · 早退",v.status());assertEquals(30,v.minutes());}
 @Test public void pair8(){var v=eval("12:15","13:30");assertEquals("迟到 · 早退",v.status());assertEquals(30,v.minutes());}
 @Test public void pair9(){var v=eval("12:10","12:45");assertEquals("迟到 · 早退",v.status());assertEquals(0,v.minutes());}
 @Test public void pair10(){var v=eval("12:00","13:00");assertEquals("迟到 · 早退",v.status());assertEquals(0,v.minutes());}
 @Test public void pair11(){var v=eval("09:00","12:00");assertEquals("早退",v.status());assertEquals(180,v.minutes());}
 @Test public void pair12(){var v=eval("13:00","18:00");assertEquals("迟到",v.status());assertEquals(300,v.minutes());}
 @Test public void pair13(){var v=eval("09:00",null);assertEquals("缺卡",v.status());assertEquals(0,v.minutes());}
 @Test public void pair14(){var v=eval(null,null);assertEquals("缺勤",v.status());assertEquals(0,v.minutes());}
 @Test public void pair15(){var v=eval("09:06",null);assertEquals("迟到 · 缺卡",v.status());assertEquals(0,v.minutes());}
 @Test public void pair16(){var v=eval("08:00","09:00");assertEquals("早退",v.status());assertEquals(60,v.minutes());}
 @Test public void beforeClose(){assertEquals("待签到",evaluate(r,d,d.atTime(17,59),false,null,null,List.of()).status());}
 @Test public void atClose(){assertEquals("缺勤",evaluate(r,d,d.atTime(18,0),false,null,null,List.of()).status());}
 @Test public void holiday(){assertFalse(evaluate(r,d,d.atTime(20,0),true,null,null,List.of()).expected());}
 @Test public void weekend(){assertFalse(evaluate(r,d.plusDays(1),d.plusDays(2).atStartOfDay(),false,null,null,List.of()).expected());}
 @Test public void sunday(){assertFalse(r.working(d.plusDays(2)));}
 @Test public void fullLeave(){var v=evaluate(r,d,d.atTime(19,0),false,null,null,List.of(new int[]{540,1080}));assertEquals(480,v.leave());assertFalse(v.expected());assertEquals("请假",v.status());}
 @Test public void morning(){assertFalse(evaluate(r,d,d.atTime(19,0),false,"13:00","18:00",List.of(new int[]{540,720})).late());}
 @Test public void afternoon(){assertFalse(evaluate(r,d,d.atTime(19,0),false,"09:00","12:00",List.of(new int[]{780,1080})).early());}
 @Test public void lunchOnly(){assertEquals(0,evaluate(r,d,d.atTime(19,0),false,null,null,List.of(new int[]{720,780})).leave());}
 @Test public void active(){assertEquals("在岗",evaluate(r,d,d.atTime(12,1),false,"09:00",null,List.of()).status());}
 @Test public void present(){assertTrue(eval("09:08",null).present());}
 @Test public void absent(){assertFalse(eval(null,null).present());}
 @Test public void leaveUnion(){assertEquals(90,evaluate(r,d,d.atTime(19,0),false,null,null,List.of(new int[]{540,600},new int[]{570,630})).leave());}
 @Test public void nonnegative(){assertEquals(0,r.minutes(890,800));}
 @Test public void salted(){assertNotEquals(Passwords.hash("12345678"),Passwords.hash("12345678"));}
 @Test public void valid(){assertTrue(Passwords.matches("12345678",Passwords.hash("12345678")));}
 @Test public void invalid(){assertFalse(Passwords.matches("12345679",Passwords.hash("12345678")));}
 @Test(expected=IllegalArgumentException.class) public void tooShort(){Passwords.hash("123");}
}
