package app.stillclock;

public final class ReleaseVersion {
    public static int compare(String a,String b){
        if(a==null||b==null||!a.matches("\\d{1,6}\\.\\d{1,6}\\.\\d{1,6}")||!b.matches("\\d{1,6}\\.\\d{1,6}\\.\\d{1,6}"))return -1;
        String[] left=a.split("\\."),right=b.split("\\.");
        for(int i=0;i<3;i++){int x=Integer.parseInt(left[i]),y=Integer.parseInt(right[i]);if(x!=y)return x>y?1:-1;}return 0;
    }
    private ReleaseVersion(){}
}
