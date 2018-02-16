package fr.wseduc.schoolbook;

import fr.wseduc.schoolbook.controllers.RelationController;
import fr.wseduc.schoolbook.controllers.SchoolBookController;
import fr.wseduc.schoolbook.controllers.StudentController;
import fr.wseduc.schoolbook.service.impl.SchoolBookRepositoryEvents;
import org.entcore.common.http.BaseServer;
import org.entcore.common.sql.SqlConf;
import org.entcore.common.sql.SqlConfs;

public class SchoolBook extends BaseServer {
	public final static String SCHEMA = "schoolbook";
	public final static String WORD_TABLE = "word";
	public final static String RESPONSE_TABLE = "response";

	@Override
	public void start() throws Exception {
		super.start();

		setRepositoryEvents(new SchoolBookRepositoryEvents());

		SqlConf schoolBookConf = SqlConfs.createConf(SchoolBookController.class.getName());
		schoolBookConf.setSchema(SCHEMA);
		schoolBookConf.setTable(WORD_TABLE);
		schoolBookConf.setResourceIdLabel("wordId");

		SqlConf relationConf = SqlConfs.createConf(RelationController.class.getName());
		relationConf.setSchema(SCHEMA);
		relationConf.setTable(RESPONSE_TABLE);

		addController(new SchoolBookController(config.getInteger("paging-size", 10)));
		addController(new RelationController());
		addController(new StudentController());

	}

}
