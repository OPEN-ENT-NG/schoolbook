import { model, notify, http, IModel, Model, Collection, BaseModel } from 'entcore/entcore';
import { _ } from 'entcore/libs/underscore/underscore';
import { $ } from "entcore/libs/jquery/jquery";

export class User extends Model{
    id: string;
    displayName: string;

     constructor(data: any){
        super(data);
    }
}
export class Response extends Model {
    id: number;
    wordId: number;
    parent: User;
    student: User;

     constructor(data: any){
        super(data);
    }
}


export class Acknowledgment extends Model {
    id: number;
    wordId: number;
    parent: User;
    student: User;

    constructor(data: any){
        super(data);
    }

}

export class Word extends Model {
    constructor(data: any){
        super(data);
    }

    save(){
        http().postJson('/schoolbook/word', this).done();
    };



}

export class Complet extends Model {
    word: Word;
    responses: Collection<Response>;
    acknowledgments: Collection<Acknowledgment>;

    constructor(data: any){
        super(data);

        this.word = new Word(data.word);
        this.collection(Response);
        this.responses.load(data.responses);

        this.collection(Acknowledgment);
        this.acknowledgments.load(data.acknowledgments);
    }
}



export class SchoolBook extends Model{
    words: Collection<Word>;
    constructor(){
        super();
    }
    sync(){
        http().get("/schoolbook/list").done((data) => {
            this.words = data;
            this.words.forEach(function(word){
                word.text = $("<span>"+word.text+"</span>").text();
            })
        })
    }
}

export let schoolBook: SchoolBook = new SchoolBook();

model.build = function () {
    schoolBook.sync();
}