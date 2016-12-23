package fr.wseduc.schoolbook.service;

import fr.wseduc.webutils.Either;
import org.entcore.common.user.UserInfos;
import org.vertx.java.core.Handler;
import org.vertx.java.core.json.JsonObject;

import java.util.List;

public interface SchoolBookService {

   void deleteWord(List<String> wordIds, UserInfos user, Handler<Either<String, JsonObject>> result);
}
