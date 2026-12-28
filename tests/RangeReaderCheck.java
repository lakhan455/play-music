package in.mehfil.music;
import java.io.*;import java.net.*;import java.util.*;
public class RangeReaderCheck {
 static void check(boolean v){if(!v)throw new AssertionError();}
 static class Fake extends HttpURLConnection {
  final byte[] data;final String mode;long start,end;boolean disconnected;
  Fake(URL u,byte[] d,String m){super(u);data=d;mode=m;}
  public int getResponseCode(){String[] r=getRequestProperty("Range").substring(6).split("-");start=Long.parseLong(r[0]);end=Math.min(Long.parseLong(r[1]),data.length-1);return mode.equals("200")?200:mode.equals("redirect")?302:206;}
  public String getHeaderField(String n){if(n.equals("Location"))return "https://evil.example/audio";if(n.equals("Content-Range"))return "bytes "+start+"-"+end+"/"+data.length;if(n.equals("ETag"))return mode.equals("changed")&&start>0?"b":"a";return null;}
  public InputStream getInputStream(){return new ByteArrayInputStream(data,(int)start,(int)(end-start+1)-(mode.equals("short")?1:0));}
  public void connect(){}public void disconnect(){disconnected=true;}public boolean usingProxy(){return false;}
 }
 interface Action {void run()throws Exception;}
 static void fails(Action a,String text)throws Exception{try{a.run();throw new AssertionError("Expected "+text);}catch(IOException e){check(e.getMessage().contains(text));}}
 public static void main(String[] args)throws Exception {
  check(JamendoPolicy.validId("123")&&!JamendoPolicy.validId("../123"));check(JamendoPolicy.allowed("https://prod-1.storage.jamendo.com/x"));check(!JamendoPolicy.allowed("http://storage.jamendo.com/x")&&!JamendoPolicy.allowed("https://storage.jamendo.com.evil.test/x")&&!JamendoPolicy.allowed("https://user@storage.jamendo.com/x"));
  byte[] data=new byte[5*1024*1024];new Random(1).nextBytes(data);List<Fake> calls=new ArrayList<>();String url="https://aac.saavncdn.com/fixture.mp4";
  RangeReader r=new RangeReader(url,u->{Fake f=new Fake(u,data,"");calls.add(f);return f;});r.open();check(r.received()==16384&&r.size()==data.length);byte[] b=new byte[1000];check(r.read(10,b,0,b.length)==1000);check(Arrays.equals(b,Arrays.copyOfRange(data,10,1010)));check(calls.size()==1);
  check(r.read(RangeReader.PREFIX-10,b,0,100)==10);check(r.read(RangeReader.PREFIX,b,0,1000)==1000);check(Arrays.equals(b,Arrays.copyOfRange(data,RangeReader.PREFIX,RangeReader.PREFIX+1000)));check(r.received()==65536);
  check(r.read(data.length-1000,b,0,1000)==1000);check(Arrays.equals(b,Arrays.copyOfRange(data,data.length-1000,data.length)));check(calls.size()==3&&r.received()<=131072);check(r.read(data.length,b,0,1)==-1&&r.read(0,b,0,0)==0);
  for(int i=1;i<9;i++)r.read(i*RangeReader.BLOCK,b,0,1);int n=calls.size();r.read(RangeReader.BLOCK,b,0,1);check(calls.size()==n+1);check(calls.stream().allMatch(f->f.disconnected));r.close();fails(()->r.read(0,b,0,1),"CLOSED");
  for(String mode:new String[]{"200","redirect","short","changed"}){RangeReader x=new RangeReader(url,u->new Fake(u,data,mode));fails(()->{x.open();x.read(RangeReader.BLOCK,b,0,1);},mode.equals("200")?"UNSUPPORTED":mode.equals("redirect")?"UNSAFE_REDIRECT":mode.equals("short")?"TRUNCATED":"CHANGED");x.close();}
  fails(()->new RangeReader("http://aac.saavncdn.com/x"),"UNSAFE");fails(()->new RangeReader("https://saavncdn.com.evil.example/x"),"UNSAFE");
  System.out.println("RANGE_READER_OK: prefix, tail seek, byte accuracy, bounded cache, validators, unsafe redirects, truncated data, cancellation");
 }
}
