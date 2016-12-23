package fr.wseduc.schoolbook;

import fr.wseduc.schoolbook.controllers.SchoolBookController;
import fr.wseduc.schoolbook.controllers.StudentController;
import org.entcore.common.http.BaseServer;
import org.entcore.common.sql.SqlConf;
import org.entcore.common.sql.SqlConfs;

public class SchoolBook extends BaseServer {
	public final static String SCHEMA = "schoolbook";

	@Override
	public void start() {
		super.start();

		SqlConf subjectConf = SqlConfs.createConf(SchoolBookController.class.getName());
		subjectConf.setSchema(SCHEMA);
		subjectConf.setTable("word");

		addController(new SchoolBookController());
		addController(new StudentController());
	}

}
