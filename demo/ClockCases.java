import java.lang.reflect.*;
import java.util.*;
import javax.servlet.http.*;
import org.springframework.ui.ExtendedModelMap;
import com.mty.cc.controller.ClockController;
import com.mty.cc.po.*;
import com.mty.cc.service.ClockService;

public class ClockCases {
    static <T> T stub(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class[]{type}, handler));
    }
    public static void main(String[] args) throws Exception {
        User employee = new User();
        employee.setId("demo01");
        HttpSession session = stub(HttpSession.class, (p,m,a) ->
            "type".equals(a[0]) ? "03" : employee);
        HttpServletRequest request = stub(HttpServletRequest.class, (p,m,a) -> session);
        List<Clock> rows = new ArrayList<>();
        ClockService service = stub(ClockService.class, (p,m,a) -> {
            if (!m.getName().equals("queryFilter")) return null;
            Map filter = (Map)a[0];
            if (!"demo01".equals(filter.get("uid")) || filter.get("time")==null)
                throw new AssertionError(filter);
            return rows;
        });
        ClockController controller = new ClockController();
        Field field = ClockController.class.getDeclaredField("clockService");
        field.setAccessible(true);
        field.set(controller,service);
        String[] expected = {"01","02","02","03","01"};
        for (int i=0;i<expected.length;i++) {
            if (i==1 || i==4) rows.add(new Clock());
            if (i==2) rows.get(0).setQtime("");
            if (i==3) rows.get(0).setQtime("18:00");
            ExtendedModelMap model = new ExtendedModelMap();
            String view = controller.findClock(1,10,null,model,request);
            Object status = model.get("status");
            System.out.printf("case=%d rows=%d qtime=%s view=%s status=%s%n",
                i+1, rows.size(),rows.isEmpty()?"-":String.valueOf(rows.get(0).getQtime()),view,status);
            if (!expected[i].equals(status) || !"ClockList".equals(view))
                throw new AssertionError(model);
        }
    }
}
