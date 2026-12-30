package de.anashabib.lyricsync.identity.adapter.in.job;

import de.anashabib.lyricsync.identity.application.port.in.ChangeRoleUseCase;
import de.anashabib.lyricsync.identity.domain.model.enums.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

/**
 * The only way to become an admin, or to stop being one: {@code --make-admin=<email>} or
 * {@code --remove-admin=<email>}, with {@code --spring.main.web-application-type=none}.
 */
@Component
@RequiredArgsConstructor
class ChangeRoleJob implements ApplicationRunner {

    private final ChangeRoleUseCase changeRole;
    private final ConfigurableApplicationContext application;

    @Override
    public void run(ApplicationArguments args) {
        boolean asked = change(args, "make-admin", Role.ADMIN) | change(args, "remove-admin", Role.MEMBER);
        if (asked && !(application instanceof WebServerApplicationContext)) {
            application.close(); // Spring's scheduler thread would keep the process alive forever
        }
    }

    private boolean change(ApplicationArguments args, String option, Role role) {
        if (!args.containsOption(option)) {
            return false;
        }
        args.getOptionValues(option).forEach(email -> changeRole.changeRole(email, role));
        return true;
    }
}
