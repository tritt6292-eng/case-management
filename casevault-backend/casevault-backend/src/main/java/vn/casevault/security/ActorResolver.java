package vn.casevault.security;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import vn.casevault.common.BusinessException;
import vn.casevault.common.MessageCode;

/**
 * Doc lai quyen tu CSDL o MOI yeu cau API. Frontend ap dung chinh sach vai tro ngay khi luu
 * ("Luu phan quyen"), doi vai tro hay khoa tai khoan cung phai co hieu luc ngay, khong cho dang nhap lai.
 * Tai khoan da bi khoa hoac khong con thi 401.
 */
@Component
public class ActorResolver {

    private final JdbcUserDetailsService users;

    public ActorResolver(JdbcUserDetailsService users) {
        this.users = users;
    }

    public AppUserDetails fresh(AppUserDetails principal) {
        if (principal == null) {
            throw new BusinessException(HttpStatus.UNAUTHORIZED, MessageCode.MSG_X08);
        }
        return users.loadById(principal.getId())
                .filter(AppUserDetails::isEnabled)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, MessageCode.MSG_X08));
    }

    public Actor actor(AppUserDetails principal) {
        return fresh(principal).toActor();
    }
}
