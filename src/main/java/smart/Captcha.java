package smart;
import jakarta.servlet.http.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.security.SecureRandom;
import javax.imageio.ImageIO;

public class Captcha extends HttpServlet {
 private final SecureRandom random=new SecureRandom();
 public void init(){getServletContext().log("验证码 Servlet 已就绪");}
 public void destroy(){getServletContext().log("验证码 Servlet 已释放");}
 protected void doGet(HttpServletRequest q,HttpServletResponse p)throws IOException {
  String code=""+(1000+random.nextInt(9000));
  q.getSession().setAttribute("code",code);q.getSession().setAttribute("expiry",System.currentTimeMillis()+120000);
  BufferedImage im=new BufferedImage(132,46,BufferedImage.TYPE_INT_RGB);
  var g=im.createGraphics();g.setColor(new Color(234,242,255));g.fillRect(0,0,132,46);
  g.setColor(new Color(175,207,255));
  for(int i=0;i<7;i++)g.drawLine(0,random.nextInt(46),132,random.nextInt(46));
  g.setFont(new Font("SansSerif",Font.BOLD,29));g.setColor(new Color(29,75,180));
  for(int i=0;i<4;i++)g.drawString(code.substring(i,i+1),14+28*i,32+random.nextInt(6));
  g.dispose();p.setContentType("image/png");ImageIO.write(im,"png",p.getOutputStream());
 }
}
