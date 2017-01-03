import { model, notify, http, IModel, Model, Collection, BaseModel } from 'entcore/entcore';
import { _ } from 'entcore/libs/underscore/underscore';
import { $ } from "entcore/libs/jquery/jquery";

let parseAndNotifyError = function (error) {
    if (error.status == 400) {
        notify.error(JSON.parse(error.responseText).error);
    } else {
        notify.error('schoolbook.notify.error');
    }
};

export class GroupOrUser extends Model {
    id: string;
    name: string;
    type: string;

    constructor(id: string, name: string, type: string) {
        super();
        this.id = id;
        this.name = name;
        this.type = type;
    }

    toString() {
        return this.name;
    }
}

export class VisibleGroupUser extends Model {
    groupOrUsers: Collection<GroupOrUser>;

    constructor() {
        super();
        this.collection(GroupOrUser);
        this.sync();
    }

    sync() {
        let that = this;
        http().get('/schoolbook/students/visibles').done((data) => {
            data.groups.forEach(function (group) {
                that.groupOrUsers.push(new GroupOrUser(group.id, group.name, 'group'))
            });

            data.users.forEach(function (user) {
                that.groupOrUsers.push(new GroupOrUser(user.id, user.username, 'user'))
            });
        });
    }
}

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
    text: string;
    constructor(data: any){
        super(data);
    }
    
    save(): Promise<Boolean> {
        return new Promise((resolve, reject) => {
            http().postJson('/schoolbook/word', this).done((data) => {
                resolve(true);
            }).error((e) => {
                parseAndNotifyError(e);
                reject();
            });
        });
    }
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