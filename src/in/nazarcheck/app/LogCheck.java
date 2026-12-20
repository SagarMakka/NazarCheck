package in.nazarcheck.app;
import java.util.*;
import java.io.*;
import java.util.zip.*;

final class LogCheck {
    private static final int MAX=64*1024*1024;
    final Engine engine;
    final Set<String> hits=new LinkedHashSet<>();
    int bytes,tokens;
    boolean truncated;
    LogCheck(Engine e){engine=e;}
    String read(InputStream input) throws IOException {
        BufferedInputStream in=new BufferedInputStream(input);
        in.mark(4);
        boolean zip=in.read()=='P'&&in.read()=='K'&&in.read()==3&&in.read()==4;
        in.reset();
        if(zip){
            ZipInputStream z=new ZipInputStream(in);
            ZipEntry entry;int count=0;boolean found=false;
            while((entry=z.getNextEntry())!=null&&++count<=512){
                String path=entry.getName().toLowerCase(Locale.ROOT);
                if(path.startsWith("bugreport")&&path.endsWith(".txt")&&!entry.isDirectory()){
                    parse(z);found=true;break;
                }
                // Reject large unrelated entries. Never extract files to disk.
                byte[] buf=new byte[8192];int n;
                while((n=z.read(buf))!=-1)if((bytes+=n)>MAX)throw new IOException();
            }
            if(!found)throw new IOException();
        }else parse(in);
        if(tokens==0)throw new IOException();
        return (truncated?"Partial check • limit reached\n":"")+tokens+" dot-separated strings checked\n"+
            (hits.isEmpty()?"No listed strings matched. This cannot rule out spyware.":hits.size()+" distinct matches\n\n"+String.join("\n\n",hits))+
            "\n\nA string may be historical, blocked or simply mentioned. This does not show who received data or prove a connection or infection.";
    }
    void parse(InputStream in)throws IOException{
        byte[] buf=new byte[16384];StringBuilder s=new StringBuilder();int n;
        while((n=in.read(buf))!=-1){
            for(int i=0;i<n;i++){
                if(++bytes>MAX||hits.size()>=80){truncated=true;return;}
                int c=buf[i]&255;
                if(c==0)throw new IOException();
                if(c>='a'&&c<='z'||c>='A'&&c<='Z'||c>='0'&&c<='9'||c=='-'||c=='.'||c=='_'){
                    if(s.length()<256)s.append((char)c);
                }else if(s.length()>0){token(s);s.setLength(0);}
            }
        }
        token(s);
    }
    void token(StringBuilder s){
        if(s.length()>255||s.indexOf(".")<1)return;
        String x=s.toString();
        if(x.endsWith("."))x=x.substring(0,x.length()-1);
        if(x.indexOf('.')<1)return;
        tokens++;
        check("P",x);check("D",x.toLowerCase(Locale.ROOT));
    }
    void check(String kind,String value){
        List<String[]> rows=engine.list.get(kind+value);
        if(rows!=null)for(String[] row:rows)hits.add(row[3]+" • "+(kind.equals("P")?"package":"host")+"\n"+value);
    }
}
