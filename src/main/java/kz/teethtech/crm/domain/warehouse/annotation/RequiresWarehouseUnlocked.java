package kz.teethtech.crm.domain.warehouse.annotation;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresWarehouseUnlocked {
}