package iq.moc.cyberguard;
import iq.moc.cyberguard.engine.*;
import java.io.*;
public class ExamplesTest {
  public static void main(String[] a) throws Exception {
    SearchEngine se=new SearchEngine(KnowledgeBase.load(new FileInputStream(a[0])));
    int ok=0,n=0;
    String[][] qs={Examples.EMPLOYEE,Examples.SPECIALIST}; String[][] ex={Examples.EMPLOYEE_EXPECT,Examples.SPECIALIST_EXPECT};
    SearchEngine.Role[] roles={SearchEngine.Role.EMPLOYEE,SearchEngine.Role.SPECIALIST};
    for(int g=0;g<2;g++) for(int i=0;i<qs[g].length;i++){ n++;
      SearchEngine.Result r=se.search(qs[g][i],roles[g],3);
      String got=r.hits.isEmpty()?"-":r.hits.get(0).unit.id; boolean pass=false;
      for(String e:ex[g][i].split("\\|")) if(e.equals(got)) pass=true;
      pass=pass&&r.confident; if(pass)ok++; else System.out.println("FAIL "+qs[g][i]+" -> "+got+" conf="+r.confident);
    }
    System.out.println("examples "+ok+"/"+n); if(ok!=n) System.exit(1);
  }
}
