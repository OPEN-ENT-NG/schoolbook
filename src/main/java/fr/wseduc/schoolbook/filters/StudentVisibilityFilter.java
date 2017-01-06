package fr.wseduc.schoolbook.filters;


import fr.wseduc.webutils.http.Binding;
import org.entcore.common.http.filter.ResourcesProvider;
import org.entcore.common.user.UserInfos;
import org.vertx.java.core.Handler;
import org.vertx.java.core.http.HttpServerRequest;

public class StudentVisibilityFilter implements ResourcesProvider{

    private enum Profile {RELATIVE}

    public StudentVisibilityFilter() {

    }

    @Override
    public void authorize(final HttpServerRequest request, final Binding binding, final UserInfos user, final Handler<Boolean> handler) {
        final String studentId = request.params().get("studentId");
        if (studentId == null || studentId.isEmpty()) {
            handler.handle(false);
            return;
        }

        if (user != null && Profile.RELATIVE.name().equalsIgnoreCase(user.getType())) {
            handler.handle(user.getChildrenIds() != null && user.getChildrenIds().contains(studentId));
            return;
        }

        handler.handle(user != null && studentId.equals(user.getUserId()));
    }
}