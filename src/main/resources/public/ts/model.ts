import { model, notify, http, IModel, Model, Collection, BaseModel } from 'entcore/entcore';
import { _ } from 'entcore/libs/underscore/underscore';

export class Response extends Model {
    id: number;
    wordId: number;
    parentId: string;
    studentId: string;
}


export class Acknowledgment extends Model {
    id: number;
    wordId: number;
    parentId: string;
    studentId: string;
}

export class Word extends Model {
    id: number;
    responses: Collection<Response>;
    acknowledgments: Collection<Acknowledgment>;

    constructor(data: any){
        super(data);

        this.collection(Response);
        this.responses.load(data.responses);

        this.collection(Acknowledgment);
        this.acknowledgments.load(data.acknowledgments);
    }
}




export class SchoolBook extends Model{
    
    constructor(){
        super();
    }
    
    sync(){
        //
    }
}

export let schoolBook = new SchoolBook();

model.build = function () {
    schoolBook.sync();
}