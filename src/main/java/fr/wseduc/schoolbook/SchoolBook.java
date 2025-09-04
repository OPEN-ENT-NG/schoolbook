package fr.wseduc.schoolbook;

import io.vertx.core.Future;
import io.vertx.core.Promise;
import fr.wseduc.schoolbook.controllers.RelationController;
import fr.wseduc.schoolbook.controllers.SchoolBookController;
import fr.wseduc.schoolbook.controllers.StudentController;
import fr.wseduc.schoolbook.service.impl.SchoolBookRepositoryEvents;
import io.vertx.core.eventbus.EventBus;
import io.vertx.core.json.JsonArray;

import org.entcore.common.http.BaseServer;
import org.entcore.common.service.impl.SqlCrudService;
import org.entcore.common.share.ShareService;
import org.entcore.common.share.impl.SqlShareService;
import org.entcore.common.sql.SqlConf;
import org.entcore.common.sql.SqlConfs;

public class SchoolBook extends BaseServer {
	public final static String SCHEMA = "schoolbook";
	public final static String WORD_TABLE = "word";
	public final static String RESPONSE_TABLE = "response";
	public final static String WORD_SHARE_TABLE = "word_shares";
	public final static String MANAGE_RIGHT_ACTION = "fr-wseduc-schoolbook-controllers-SchoolBookController|deleteWord";

	@Override
	public void start(Promise<Void> startPromise) throws Exception {
		final Promise<Void> promise = Promise.promise();
		super.start(promise);

		promise.future().compose(init -> initSchoolBook()).onComplete(startPromise);
	}

	public Future<Void> initSchoolBook() {
		final EventBus eb = getEventBus(vertx);

		setRepositoryEvents(new SchoolBookRepositoryEvents(vertx));

		SqlConf schoolBookConf = SqlConfs.createConf(SchoolBookController.class.getName());
		schoolBookConf.setSchema(SCHEMA);
		schoolBookConf.setTable(WORD_TABLE);
		schoolBookConf.setResourceIdLabel("id");
		schoolBookConf.setShareTable(WORD_SHARE_TABLE);

		SqlConf relationConf = SqlConfs.createConf(RelationController.class.getName());
		relationConf.setSchema(SCHEMA);
		relationConf.setTable(RESPONSE_TABLE);

		final ShareService shareService = new SqlShareService(getSchema(),WORD_SHARE_TABLE, eb, securedActions, null);
		//schoolbook controller
		SchoolBookController schoolBookController = new SchoolBookController(config.getInteger("paging-size", 10));
		SqlCrudService schoolbookSqlCrudService = new SqlCrudService(getSchema(), WORD_TABLE, WORD_SHARE_TABLE, new JsonArray().add("*"), new JsonArray().add("*"), true);
		schoolBookController.setCrudService(schoolbookSqlCrudService);
		schoolBookController.setShareService(shareService);
		addController(schoolBookController);

		final RelationController relationController = new RelationController();
		relationController.setShareService(shareService);
		addController(relationController);
		addController(new StudentController());
		return Future.succeededFuture();
	}

}
