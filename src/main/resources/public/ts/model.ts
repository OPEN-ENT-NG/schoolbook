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
        data.parentId = data.parent_id;
        data.parentName = data.parent_name;
        delete data.parent_id;
        delete data.parent_name;
        super(data);        
    }
}

export class Acknowledgment extends Model {
    id: number;
    parentId: string;
    parentName: string;

    constructor(data: any){
        data.parentId = data.parent_id;
        data.parentName = data.parent_name;
        delete data.parent_id;
        delete data.parent_name;
        super(data);
    }
}

export abstract class Word extends Model{
    id: number;
    title: string;
    text: string;
    sendingDate: string;
    reply: boolean;
    category: string;

    constructor(data: any){
        data.sendingDate = data.sending_date;
        delete data.sending_date;
        super(data);
    }
}

export class NewWord extends Model{

    constructor(data: any){
        super(data)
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

export class OwnerWord extends Word {
    total: number;
    respNumber: number;
    ackNumber: number;

    constructor(data: any){
        data.respNumber = data.resp_number;
        data.ackNumber = data.ack_number;
        delete data.resp_number;
        delete data.ack_number;
        super(data);
    }
}

export class UserWord extends Word {
    owner: string;
    ownerName: string;
    responses: Collection<Response>;
    acknowledgments: Collection<Acknowledgment>;


    constructor(data: any) {
        data.ownerName = data.owner_name
        delete data.owner_name;
        super(data);
        this.collection(Response);
        this.responses.load(data.responses)
        this.collection(Acknowledgment);
        this.acknowledgments.load(data.acknowledgments)
    }
}

export class SchoolBook extends Model{
    words: Collection<Word>;
    eof: boolean;
    loading: boolean;

    constructor(){
        super();
        this.eof=false;
        this.loading=false;
        this.collection(Word);
    }

    clearWords(){
        this.eof=false;
        this.loading=false;
        this.words.removeAll();
    }

    loadWordsOwner(content: any){
        if(this.eof || this.loading)
            return;
        this.loading = true;
        http().postJson("/schoolbook/list", content).done((words) => {
            if(words.length == 0){
                this.eof=true;
            }else{
                words.forEach((word) => {
                    this.words.push(new OwnerWord(word));
                })
            }
            this.loading = false;
        })
    }

    loadWordsUser(page: number, studentId: string){
        if(this.eof || this.loading)
            return;
        this.loading = true;
        http().get("/schoolbook/list/"+page+"/"+studentId).done((words) => {
            if(words.length == 0){
                this.eof=true;
            }else{
                words.forEach((word) => {
                    if(!word.responses)
                        word.responses=[]
                    if(!word.acknowledgments)
                        word.acknowledgments=[]
                    this.words.push(new UserWord(word));
                })
            }
            this.loading = false;
        })
    }
}

export let schoolBook: SchoolBook = new SchoolBook();
