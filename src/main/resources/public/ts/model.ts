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

export class Response extends Model {
    id: number;
    parentId: string;
    parentName: string;
    comment: string;

     constructor(data: any){
        super(data);
        this.formJson(data);
        
    }

    formJson(data: any){
        this.parentId = data.parent_id;
        this.parentName = data.parent_name;
    };
}

export class Acknowledgment extends Model {
    id: number;
    parentId: string;
    parentName: string;

     constructor(data: any){
        super(data);
        this.formJson();
    }

    formJson(){
        this.parentId = this.parent_id;
        this.parentName = this.parent_name;
    }

}

export abstract class Word extends Model{
    id: number;
    title: string;
    text: string;
    sendingDate: string;
    reply: boolean;
    category: string;

    fromJson(){
        this.sendingDate = this.sending_date;
        delete this.sending_date;
    }
}

export class OwnerWord extends Word {
    total: number;
    respNumber: number;
    ackNumber: number;

    constructor(data: any){
        super(data);
        this.fromJson();
    }
    fromJson(){
        super.fromJson();
        this.respNumber = this.resp_number;
        this.ackNumber = this.ack_number;
        delete this.resp_number;
        delete this.ack_number;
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

export class UserWord extends Word {
    owner: string;
    ownerName: string;
    responses: Collection<Response>;
    acknowledgments: Collection<Acknowledgment>;


    constructor(data: any) {
        super(data);
        this.collection(Response);
        this.collection(Acknowledgment);
        this.fromJson();
    }

    fromJson(){
        super.fromJson();
        this.ownerName = this.owner_name;
        delete this.owner_name
    }

}

export class SchoolBook extends Model{
    words: Collection<Word>;

    constructor(){
        super();
        this.collection(Word);
    }

   
    loadWordsOwner(content: any){
        http().postJson("/schoolbook/list", content).done((words) => {
            words.forEach((word) => {
                this.words.push(new OwnerWord(word));
            })
        })
    }

    loadWordsUser(page: number, studentId: string){
        http().get("/schoolbook/list/"+page+"/"+studentId).done((words) => {
            words.forEach((word) => {
                if(!word.responses)
                    word.responses=[]
                if(!word.acknowledgments)
                    word.acknowledgments=[]
                this.words.push(new UserWord(word));
            })
        })
    }
}

export let schoolBook: SchoolBook = new SchoolBook();
