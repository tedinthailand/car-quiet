package app.carquiet;
public class T {
  static void ck(boolean b,String n){ if(!b) throw new AssertionError(n); System.out.println("ok  "+n); }
  public static void main(String[] x){
    GuardLogic g=new GuardLogic();
    ck(g.tick(0,true)==0,"idle: never pauses");
    g.arm(1000,20000);
    ck(g.tick(1000,true)==1,"already playing at connect: paused at once");
    ck(g.tick(1200,true)==0,"gives app time to react");
    ck(g.tick(1600,true)==1,"retry"); ck(g.tick(2200,true)==2,"third try uses stronger pause");
    ck(g.tick(2400,false)==0,"quiet"); ck(g.tick(2500,true)==1,"restart by car: paused immediately");
    g.tick(2700,false); g.arm(9000,20000);
    ck(g.tick(25000,true)==1,"later connect event extends window");
    ck(g.tick(29000,true)==0 && !g.active(29000),"window ends: user can play");
    g.arm(50000,20000); g.disarm(); ck(g.tick(50001,true)==0,"stop early");
  }
}
