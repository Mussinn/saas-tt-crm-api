//package kz.teethtech.crm.shared.annotation;
//
//import org.springframework.web.bind.annotation.RestController;
//import org.springframework.web.bind.annotation.RequestMapping;
//import org.springframework.core.annotation.AliasFor;
//import java.lang.annotation.*;
//
//@Target(ElementType.TYPE)
//@Retention(RetentionPolicy.RUNTIME)
//@Documented
//@RestController
//@RequestMapping
//public @interface ApiV1RestController {
//
//    @AliasFor(annotation = RequestMapping.class, attribute = "value")
//    String[] value() default {};
//}