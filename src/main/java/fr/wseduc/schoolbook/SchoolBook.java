package fr.wseduc.schoolbook;

import fr.wseduc.schoolbook.controllers.RelationController;
import fr.wseduc.schoolbook.controllers.SchoolBookController;
import fr.wseduc.schoolbook.controllers.StudentController;
import org.entcore.common.http.BaseServer;
import org.entcore.common.sql.SqlConf;
import org.entcore.common.sql.SqlConfs;

public class SchoolBook extends BaseServer {
	public final static String SCHEMA = "schoolbook";
	public final static String WORD_TABLE = "word";

	@Override
	public void start() {
		super.start();

		SqlConf schoolBookConf = SqlConfs.createConf(SchoolBookController.class.getName());
		schoolBookConf.setSchema(SCHEMA);
		schoolBookConf.setTable(WORD_TABLE);
		schoolBookConf.setResourceIdLabel("wordId");

		addController(new SchoolBookController(config.getInteger("paging-size", 10)));
		addController(new RelationController());
		addController(new StudentController());

	}

}
