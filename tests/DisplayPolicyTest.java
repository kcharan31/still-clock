import app.stillclock.DisplayPolicy;
public class DisplayPolicyTest {
 static void check(float expected,float actual,String label){if(Math.abs(expected-actual)>.0001)throw new AssertionError(label+": "+actual);System.out.println("PASS "+label);}
 public static void main(String[] args){
  check(.03f,DisplayPolicy.brightness(70,true,true,23),"Night caps existing high brightness");
  check(.03f,DisplayPolicy.brightness(70,true,true,6),"Night includes early morning");
  check(.10f,DisplayPolicy.brightness(70,true,true,7),"Day cap begins at seven");
  check(.10f,DisplayPolicy.brightness(70,true,true,21),"Day cap before ten pm");
  check(.03f,DisplayPolicy.brightness(70,true,true,22),"Night cap begins at ten pm");
  check(.02f,DisplayPolicy.brightness(2,true,true,23),"Do not brighten a dimmer user setting");
  check(.70f,DisplayPolicy.brightness(70,false,true,23),"Leaving desk restores normal brightness");
  check(.70f,DisplayPolicy.brightness(70,true,false,23),"User can disable economy cap");
 }
}
