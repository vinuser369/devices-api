package com.vinu.devices.repository;

import com.vinu.devices.entity.Device;
import com.vinu.devices.entity.DeviceState;
import jakarta.persistence.criteria.Expression;
import org.hibernate.query.criteria.HibernateCriteriaBuilder;
import org.springframework.data.jpa.domain.Specification;

/** Optional filters for device listings. A null value means "do not filter". */
public final class DeviceSpecifications {

    private DeviceSpecifications() {
    }

    /** Ignores upper and lower case. The database changes both sides, so they follow the same rules as the index. */
    public static Specification<Device> hasBrand(String brand) {
        return (device, query, builder) -> {
            if (brand == null) {
                return null;
            }
            // value() sends the text as a parameter, while the standard literal() would write it into the SQL
            Expression<String> text = ((HibernateCriteriaBuilder) builder).value(brand);
            return builder.equal(builder.lower(device.get("brand")), builder.lower(text));
        };
    }

    public static Specification<Device> hasState(DeviceState state) {
        return (device, query, builder) -> state == null ? null : builder.equal(device.get("state"), state);
    }
}
