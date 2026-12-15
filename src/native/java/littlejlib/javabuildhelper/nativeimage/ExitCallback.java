package littlejlib.javabuildhelper.nativeimage;

import org.graalvm.nativeimage.c.function.CFunctionPointer;
import org.graalvm.nativeimage.c.function.InvokeCFunctionPointer;

/** jr's void(*)(void), called when the app exits through System.exit. */
public interface ExitCallback extends CFunctionPointer {
    @InvokeCFunctionPointer
    void invoke();
}
