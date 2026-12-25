import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.regex.*;

public class AppointmentLab {
    static final Path output=Path.of("target");
    static final String prefix="WebRoot/";
    static Map<Integer,String> labels(String file,String pattern) throws Exception {
        Matcher m=Pattern.compile(pattern).matcher(Files.readString(Path.of(prefix+file)));
        Map<Integer,String> result=new TreeMap<>();
        while(m.find()) result.put(Integer.valueOf(m.group(1)),m.group(2));
        return result;
    }
    static void report(Connection db,String name,String heading,String caption,String filter,
                       Map<Integer,String> labels,String expected) throws Exception {
        // Only the fixed filters below are used. Read synthetic numeric IDs and dates only.
        String query="SELECT id,hyaccount,fwyid,yydate,state FROM yuyue WHERE "+filter+" ORDER BY id";
        StringBuilder rows=new StringBuilder();
        StringJoiner check=new StringJoiner(",");
        try(Statement s=db.createStatement();ResultSet rs=s.executeQuery(query)){
            while(rs.next()){
                int id=rs.getInt(1), teacher=rs.getInt(3), state=rs.getInt(5);
                String who=rs.getString(2);
                if(!Set.of("A","B").contains(who)||!labels.containsKey(state)) throw new IllegalStateException(name);
                check.add(id+"/"+state);
                rows.append("<tr><td>"+id+"</td><td>"+who+"</td><td>"+teacher+"</td><td>"+rs.getDate(4)
                    +"</td><td class=s"+state+">"+state+" · "+labels.get(state)+"</td></tr>");
            }
        }
        if(!expected.equals(check.toString())) throw new IllegalStateException(name+" unexpected demo rows");
        String html="""
        <!doctype html><meta charset=utf-8><style>
        body{font:23px 'Microsoft YaHei',sans-serif;background:#f3f6f6;color:#183449;margin:50px}
        header{font:bold 19px Arial;letter-spacing:3px;color:#15756a}h1{margin:24px 0 8px;font-size:42px}
        p{font-size:21px;color:#476071;margin:0 0 30px}table{width:100%;border-collapse:collapse;background:white}
        th,td{text-align:left;padding:17px 24px;border-bottom:1px solid #dfe9ed}th{background:#183449;color:white}
        .s1{color:#855100}.s2{color:#007154}.s3{color:#b13528}footer{margin-top:25px;color:#506471;font-size:18px}
        </style><header>APPOINTMENT LAB　 /　 JAVA + MYSQL</header>
        """+"<h1>"+heading+"</h1><p>"+caption+"</p><table><tr><th>预约号</th><th>学生</th><th>导师编号</th><th>预约日期</th><th>状态与页面文案</th></tr>"
            +rows+"</table><footer>本地模拟数据　 /　 JDBC 查询报告　 /　 "+name+".html</footer>";
        Files.writeString(output.resolve(name+".html"),html);
        System.out.println(name+" OK "+check);
    }
    public static void main(String[] args) throws Exception {
        Files.createDirectories(output);
        String pattern="getState\\(\\)==([123])\\)\\{%>\\s*([一-龥]+)";
        var student=labels("e/huiyuan/yuyuemanager.jsp",pattern);
        var staff=labels("admin/yuyuesp.jsp",pattern);
        var form=labels("admin/yuyuespnext.jsp","value=\"([23])\"\\s+name=\"state\"[^>]*>\\s*([一-龥]+)");
        if(!"拒绝".equals(form.get(3))||!"时间冲突".equals(student.get(3))||!student.equals(staff))
            throw new IllegalStateException("Check JSP wording");
        int port=Integer.parseInt(System.getenv().getOrDefault("DB_PORT","3306"));
        String url="jdbc:mysql://127.0.0.1:"+port+"/appointment_demo?useSSL=false&characterEncoding=UTF-8";
        try(Connection db=DriverManager.getConnection(url,System.getenv("DB_USER"),System.getenv("DB_PASSWORD"))){
            db.setAutoCommit(false);
            try(Statement s=db.createStatement()){
                report(db,"initial","四条申请，全部等待审批","按预约号排序，同一个日期可以有多条记录。","1=1",staff,"101/1,102/1,103/1,104/1");
                report(db,"student","学生 A 看到的申请","按学生账号筛选，包含两位导师。","hyaccount='A'",student,"101/1,103/1,104/1");
                report(db,"teacher","导师 7 收到的申请","按导师编号筛选，包含两位学生。","fwyid=7",staff,"101/1,102/1,104/1");
                report(db,"both","同时满足两个条件","学生 A 与导师 7 的交集，日期不同。","hyaccount='A' AND fwyid=7",staff,"101/1,104/1");
                if(s.executeUpdate("UPDATE yuyue SET state=CASE id WHEN 101 THEN 2 ELSE 3 END WHERE id IN (101,102) AND state=1")!=2)
                    throw new IllegalStateException("Check fixture");
                report(db,"review","审批表单的两个选项","模拟分别提交状态 2 和 3，按表单文字显示。","id IN (101,102)",form,"101/2,102/3");
                report(db,"result","列表如何显示审批结果","同一个状态 3，在这里读作时间冲突。","1=1",student,"101/2,102/3,103/1,104/1");
            } finally { db.rollback(); }
            report(db,"reset","回滚后重新查询","四条记录恢复到实验前的状态。","1=1",student,"101/1,102/1,103/1,104/1");
        }
    }
}
