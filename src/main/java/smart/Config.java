package smart;
import com.zaxxer.hikari.*;
import javax.sql.DataSource;
import org.springframework.context.annotation.*;
import org.springframework.web.servlet.config.annotation.*;
import org.springframework.web.servlet.view.InternalResourceViewResolver;
import org.springframework.web.multipart.support.StandardServletMultipartResolver;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.mybatis.spring.*;
import org.mybatis.spring.annotation.MapperScan;

@Configuration @ComponentScan("smart") @EnableWebMvc @EnableTransactionManagement
@EnableAspectJAutoProxy(proxyTargetClass=true)
@MapperScan(basePackages="smart",annotationClass=org.apache.ibatis.annotations.Mapper.class)
public class Config implements WebMvcConfigurer {
 @Bean(destroyMethod="close") public HikariDataSource pool(){
  var c=new HikariConfig();
  c.setJdbcUrl("jdbc:mysql://127.0.0.1:33319/smart_attendance?characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&sslMode=DISABLED");
  c.setDriverClassName("com.mysql.cj.jdbc.Driver"); c.setUsername("attendance");
  c.setPassword(System.getenv("SMART_PASSWORD"));c.setMaximumPoolSize(8);
  return new HikariDataSource(c);
 }
 @Bean public JdbcTemplate jdbc(DataSource ds){return new JdbcTemplate(ds);}
 @Bean public DataSourceTransactionManager tx(DataSource ds){return new DataSourceTransactionManager(ds);}
 @Bean public SqlSessionFactoryBean sqlSessionFactory(DataSource ds){
  var b=new SqlSessionFactoryBean();b.setDataSource(ds);return b;
 }
 @Bean public InternalResourceViewResolver views(){return new InternalResourceViewResolver("/WEB-INF/",".jsp");}
 @Bean public StandardServletMultipartResolver multipartResolver(){return new StandardServletMultipartResolver();}
 public void addResourceHandlers(ResourceHandlerRegistry r){
  r.addResourceHandler("/static/**").addResourceLocations("/static/");
  r.addResourceHandler("/webjars/**").addResourceLocations("classpath:/META-INF/resources/webjars/");
 }
 public void addInterceptors(InterceptorRegistry r){r.addInterceptor(new Gate()).addPathPatterns("/api/**","/excel/**");}
}
