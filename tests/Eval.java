import iq.moc.cyberguard.engine.*;
import java.io.*; import java.util.*;
public class Eval {
  public static void main(String[] a) throws Exception {
    KnowledgeBase kb = KnowledgeBase.load(new FileInputStream(a[0]));
    long t0=System.nanoTime(); SearchEngine se = new SearchEngine(kb); long t1=System.nanoTime();
    int n=0, top1=0, top3=0, noneOk=0, noneN=0, conf=0, confWrong=0; boolean verbose=a.length>2;
    long qt=0;
    BufferedReader r=new BufferedReader(new InputStreamReader(new FileInputStream(a[1]),"UTF-8"));
    String line;
    while((line=r.readLine())!=null){ if(line.trim().isEmpty())continue;
      String[] p=line.split("\t"); Set<String> exp=new HashSet<String>(Arrays.asList(p[1].split(",")));
      long s=System.nanoTime(); SearchEngine.Result res=se.search(p[0],SearchEngine.Role.EMPLOYEE,3); qt+=System.nanoTime()-s;
      if(exp.contains("NONE")){ noneN++; boolean ok=res.outOfScope; if(ok)noneOk++;
        System.out.println((ok?"OK   ":"FAIL ")+"[NONE] "+p[0]+" -> "+(res.hits.isEmpty()?"-":res.hits.get(0).unit.id+String.format(" s=%.1f c=%.2f",res.hits.get(0).score,res.hits.get(0).coverage))); continue;}
      n++;
      String t1id=res.hits.isEmpty()?"-":res.hits.get(0).unit.id;
      boolean h1=exp.contains(t1id), h3=false; for(SearchEngine.Hit h:res.hits) if(exp.contains(h.unit.id)) h3=true;
      if(h1)top1++; if(h3)top3++; if(res.confident){conf++; if(!h1)confWrong++;}
      if(!h1||verbose){ StringBuilder sb=new StringBuilder(); for(SearchEngine.Hit h:res.hits) sb.append(h.unit.id).append(String.format("(%.1f,%.2f) ",h.score,h.coverage));
        System.out.println((h1?"OK   ":(h3?"TOP3 ":"FAIL "))+p[0]+" | want "+p[1]+" | got "+sb+(res.outOfScope?" [OOS]":"")); }
    }
    System.out.printf("index %.0f ms; avg query %.1f ms%n",(t1-t0)/1e6,qt/1e6/(n+noneN));
    System.out.printf("top1 %d/%d  top3 %d/%d  confident %d (wrong %d)  out-of-scope ok %d/%d%n",top1,n,top3,n,conf,confWrong,noneOk,noneN);
  }
}
