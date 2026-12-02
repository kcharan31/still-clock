import app.stillclock.OrientationPolicy;
import app.stillclock.ReleaseVersion;
public class UpdateAndRotationTest {
    static void check(boolean condition,String name){if(!condition)throw new AssertionError(name);System.out.println("PASS "+name);}
    public static void main(String[] args){
        check(OrientationPolicy.requested("auto")==2,"Follow phone uses USER, not a sensor override");
        check(OrientationPolicy.requested(null)==2,"Unset rotation respects phone");
        check(OrientationPolicy.requested("landscape")==0,"Explicit landscape is fixed landscape");
        check(OrientationPolicy.requested("portrait")==1,"Explicit portrait is fixed portrait");
        check(OrientationPolicy.requested("auto",true)==0,"Full-screen button forces landscape with phone rotation locked");
        check(OrientationPolicy.requested("portrait",true)==0,"Desk mode overrides ordinary portrait setting");
        check(OrientationPolicy.requested("auto",false)==2,"Leaving full screen restores phone rotation preference");
        check(ReleaseVersion.compare("1.1.0","1.0.0")>0,"New minor release offered");
        check(ReleaseVersion.compare("1.1.1","1.1.0")>0,"This patch is offered to existing 1.1.0 users");
        check(ReleaseVersion.compare("1.1.0","1.1.0")==0,"Current release not offered");
        check(ReleaseVersion.compare("1.0.0","1.1.0")<0,"Downgrade not offered");
        check(ReleaseVersion.compare("1.10.0","1.9.9")>0,"Numeric rather than lexical version comparison");
        check(ReleaseVersion.compare("2.0.0","1.99.99")>0,"Major release offered");
        check(ReleaseVersion.compare("not-a-version","1.1.0")<0,"Malformed remote version rejected");
        check(ReleaseVersion.compare("999999999999.0.0","1.1.0")<0,"Oversized version rejected");
        System.out.println("15 update and rotation policy tests passed.");
    }
}
