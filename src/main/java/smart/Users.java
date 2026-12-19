package smart;
import org.apache.ibatis.annotations.*;
import java.util.*;
@Mapper
public interface Users {
 record Person(int id,String account,String name,int dept,int rid,int active,String phone,String department,Integer avatar,int canExport){}
 List<Person> people(Map<String,Object> filters);
 int add(Map<String,Object> row);
 int edit(Map<String,Object> row);
 int removeEmpty(int id);
 List<Map<String,Object>> punches(@Param("ids") List<Integer> ids,@Param("a") String a,@Param("b") String b);
}
