package onion.compiler.tools;

import org.junit.Test;

public class BeanSpec extends ShellTest {
    // Bean class with setter function as member reference

    // compiles
    @Test public void test1Compiles() {
        var resultBean = run("""

             class Bean conforms Serializable {
               var value: Int
             public:
               def this {
               }

               def this(value :Int){
                 this.value = value
               }

               def getValue :Int = this.value

               def setValue(value :Int) : void {
                 this.value = value
               }

               def toString :String = "Bean(value = " + this.value + ")"

               static def main(args: String[]): String {
                 val bean: Bean = new Bean
                 bean.value = 200 // The reference of setter functions!
                 return JInteger::toString(bean.value)
               }
             }
            \s\s\s\s\s\s\s\s\
            """, "None");
        assertSuccess("200", resultBean);
    }
}
