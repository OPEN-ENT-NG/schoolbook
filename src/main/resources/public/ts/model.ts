import { model, notify, http, IModel, Model, Collection, BaseModel, Shareable, Rights } from 'entcore';
import { moment } from 'entcore';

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
    groupOrUser: string;
    profile: string;
    structureName: string;
    exclude: boolean;

    constructor(id: string, name: string, type: string, profile: string, structureName:string) {
        super();
        this.id = id;
        this.name = name;
        this.type = type;
        this.groupOrUser = type;
        this.profile = profile;
        this.structureName = structureName;
    }

    findMembers():Promise<Boolean> {
        return new Promise((resolve, reject) => {
            if(this.type == 'group') {
                http().get('/communication/visible/group/' + this.id).done(data => {
                    data = data.filter(user => user.type == 'Student');
                    data.forEach(user => {
                        // edit user attributes to match groupsUsersSelector directive requirements
                        user.name = user.displayName;
                        user.displayName = '';
                        user.profile = user.type;
                        user.groupId = this.id;
                        user.groupOrUser = 'user';

                    });
                    this['members'] = data;
                    resolve(true);
                }).error(e => reject());
            }
        });
    }

    toString() {
        return this.name;
    }
}

export class VisibleGroupUser extends Model {
    groupOrUsers: Collection<GroupOrUser>;

    constructor() {
        super();
        (this as Model).collection(GroupOrUser);
        this.sync();
    }

    sync() {
        let that = this;
        http().get('/schoolbook/students/visibles').done((data) => {
            data.groups.forEach(function (group) {
                that.groupOrUsers.push(new GroupOrUser(group.id, group.name, 'group', group.profile, group.structureName), false)
            });

            data.users.forEach(function (user) {
                that.groupOrUsers.push(new GroupOrUser(user.id, user.username, 'user', user.profile, user.structureName), false)
            });
        });
    }
}

export class Response extends Model {
    id: number;
    owner: string;
    parentName: string;
    comment: string;
    modified: string;

    constructor(data: any) {
        data.parentName = data.parent_name;
        delete data.parent_name;
        super(data);
    }
}

export class Acknowledgment extends Model {
    id: number;
    owner: string;
    parentName: string;

    constructor(data: any) {
        data.parentName = data.parent_name;
        delete data.parent_name;
        super(data);
    }
}

export abstract class Word extends Model implements Shareable {
    id: number;
    title: string;
    text: string;
    sendingDate: string;
    reply: boolean;
    category: string;
    rights: Rights<Word>;
    shared: any;
    ownerId: string;
    ownerName: string;
    owner: { userId: string, displayName: string };
    get _id() { return this.id }
    get myRights() {
        return this.rights.myRights;
    }
    constructor(data: any) {
        data.sendingDate = data.sending_date;
        delete data.sending_date;
        //fix owner name
        data.ownerName = data.owner_name
        delete data.owner_name;
        //fix owner id
        data.ownerId = data.owner_id || data.owner;
        delete data.owner;
        delete data.owner_id;
        super(data);
        this.owner = { userId: this.ownerId, displayName: this.ownerName }
        this.rights = new Rights(this);
        this.rights.fromBehaviours();
    }
}

export class NewWord extends Word {
    selectedGroups: GroupOrUser[];
    selectedUsers: GroupOrUser[];
    count: number;

    constructor() {
        super({});
        this.reply = false;
        this.category = "various";
        this.selectedGroups = [];
        this.selectedUsers = [];
    }

    countOfStudents() {
        this.count = 0;

        this.selectedUsers.forEach(u => {
            if(!u.exclude) {
                this.count++;
            }
        });
    }

    async selectGroupOrUserItem(selected:GroupOrUser) {
        if (selected.type == 'group') {
            if(this.selectedGroups.indexOf(selected) < 0) {
                this.selectedGroups.push(selected);

                await selected.findMembers();
                this.selectedUsers = this.selectedUsers.concat(selected['members']);
            }
        } else {
            if (this.selectedUsers.indexOf(selected) < 0)
                this.selectedUsers.push(selected);
        }
    }

    removeGroupOrUserItem(selected: GroupOrUser) {
        if (selected.type == 'group') {
            var index = this.selectedGroups.indexOf(selected);
            if (index !== -1) {
                this.selectedGroups.splice(index, 1);
            }
        } else {
            var index = this.selectedUsers.indexOf(selected);
            if (index !== -1) {
                this.selectedUsers.splice(index, 1);
            }
        }
    }

    create(): Promise<Boolean> {
        // filter excluded users in userList
        this.selectedUsers = this.selectedUsers.filter(u => !u.exclude);
        // remove attributes not validated by the creation API (cf. school-book/src/main/resources/jsonschema/createWord.json)
        this.selectedUsers.forEach(u => {
            delete u['displayName'];
            delete u['groupId'];
            delete u.groupOrUser;
            delete u['login'];
            delete u.type;
            delete u.selected;
        })

        return new Promise((resolve, reject) => {
            http().postJson('/schoolbook/word', this.toJSON()).done((data) => {
                resolve(true);
            }).error((e) => {
                parseAndNotifyError(e);
                reject();
            });
        });
    }

    toJSON() {
        return {
            title: this.title,
            text: this.text,
            sendingDate: this.sendingDate,
            reply: this.reply,
            category: this.category,
            userList: this.selectedUsers
        };
    }

    private cleanGroupOrUser(list) {
        list.forEach(function (item) {
            delete item.type;
        });
        return list;
    }
}

export class OwnerWord extends Word {
    total: number;
    respNumber: number;
    ackNumber: number;

    constructor(data: any) {
        data.respNumber = data.resp_number;
        data.ackNumber = data.ack_number;
        delete data.resp_number;
        delete data.ack_number;
        super(data);
    }

    getWord(wordId: number): Promise<Boolean> {
        this.id = wordId;
        return new Promise((resolve, reject) => {
            http().get('/schoolbook/word/' + this.id).done((data) => {
                this.title = data.title;
                this.text = data.text;
                this.sendingDate = data.sending_date;
                resolve(true);
            }).error((e) => {
                parseAndNotifyError(e);
                reject();
            });
        });
    }

    save(): Promise<Boolean> {
        if (this.id) {
            return new Promise((resolve, reject) => {
                http().putJson('/schoolbook/word/' + this.id, this.toJSON()).done((data) => {
                    resolve(true);
                }).error((e) => {
                    parseAndNotifyError(e);
                    reject();
                });
            });
        }
    }

    remove(): Promise<Boolean> {
        if (this.id) {
            return new Promise((resolve, reject) => {
                http().delete('/schoolbook/delete/' + this.id).done((data) => {
                    resolve(true);
                }).error((e) => {
                    parseAndNotifyError(e);
                    reject();
                });
            });
        }
    }

    toJSON() {
        return {
            title: this.title,
            text: this.text
        };
    }
}

export class UserWord extends Word {
    responses: Collection<Response>;
    acknowledgments: Collection<Acknowledgment>;
    userResponse: Response;

    constructor(data: any) {
        super(data);
        this.userResponse = new Response({});
        (this as Model).collection(Response);
        this.responses.load((data.responses) ? data.responses : []);
        (this as Model).collection(Acknowledgment);
        this.acknowledgments.load((data.acknowledgments) ? data.acknowledgments : []);
    }

    containsResp(): boolean {
        let r = this.responses.find((resp) => {
            if (resp.owner === model.me.userId)
                return true;
            return false;
        })
        if (r) {
            this.userResponse = r;
            return true;
        }
        return false;
    }

    containsAck(): boolean {
        let a = this.acknowledgments.find((ack) => {
            if (ack.owner === model.me.userId)
                return true;
            return false;
        })
        if (a)
            return true;
        return false;
    }

    getUserResponse(): string {
        if (!this.userResponse.comment)
            this.containsResp();
        return this.userResponse.comment;
    }

    respToJson(comment: string, studentId?: string) {
        return {
            text: comment,
            studentId: studentId

        }
    }

    addNewRespons(id: number, comment: string) {
        this.userResponse.id = id;
        this.userResponse.owner = model.me.userId;
        this.userResponse.parentName = model.me.username;
        this.userResponse.comment = comment;
        this.responses.push(this.userResponse);
    }

    addNewAck(id: number) {
        let ack = new Acknowledgment({});
        ack.id = id;
        ack.owner = model.me.userId;
        ack.parentName = model.me.username;
        this.acknowledgments.push(ack);
    }

    saveResp(studentId: string, comment: string): Promise<Boolean> {
        return new Promise((resolve, reject) => {
            http().postJson('/schoolbook/relation/reply/' + this.id, this.respToJson(comment, studentId)).done((data) => {
                this.addNewRespons(data.response_id, comment);
                if (data.acknowledgment_id != undefined) {
                    this.addNewAck(data.acknowledgment_id);
                }
                resolve(true);
            }).error((e) => {
                parseAndNotifyError(e);
                reject();
            });
        });
    }

    editResp(comment: string): Promise<Boolean> {
        return new Promise((resolve, reject) => {
            http().putJson('schoolbook/relation/reply/' + this.id + '/' + this.userResponse.id, this.respToJson(comment)).done((data) => {
                this.userResponse.comment = comment;
                this.userResponse.modified = moment().format();
                resolve(true);
            }).error((e) => {
                parseAndNotifyError(e);
                reject();
            });
        });
    }

    saveAck(studentId: string): Promise<Boolean> {
        return new Promise((resolve, reject) => {
            http().post('/schoolbook/relation/acknowledge/' + this.id + '/' + studentId).done((data) => {
                this.addNewAck(data.acknowledgment_id);
                resolve(true);
            }).error((e) => {
                parseAndNotifyError(e);
                reject();
            });
        });
    }


}

export class Report extends Model {
    word: OwnerWord;
    userWords: Collection<UserWord>;

    constructor(wordId, resolveCallback?: Function, rejectCallback?: Function) {
        super();
        (this as Model).collection(UserWord);
        this.loadReport(wordId).then((bool) => {
            if (bool)
                resolveCallback();
        }, (reason) => {
            console.log(reason)
            rejectCallback();
        });
    }

    loadReport(wordId): Promise<Boolean> {
        return new Promise((resolve, reject) => {
            http().get("/schoolbook/report/" + wordId).done((data) => {
                this.word = new OwnerWord(data.word);
                this.userWords.load(data.report);
                resolve(true);
            }).error((e) => {
                parseAndNotifyError(e);
                reject();
            });
        });
    }
}
export enum SchoolBookFilter {
    Any = "Any",
    Owned = "Owned",
    Shared = "Shared"
}
export interface SchoolbookFilters {
    filter: SchoolBookFilter
}
const schoolbookFiltersDefault: SchoolbookFilters = { filter: SchoolBookFilter.Any }
export class SchoolBook extends Model {
    words: Collection<Word>;
    eof: boolean;
    loading: boolean;
    page: number;

    constructor() {
        super();
        (this as Model).collection(Word);
        this.clearWords();
    }

    clearWords() {
        this.eof = false;
        this.loading = false;
        this.page = 0;
        this.words.removeAll();
    }

    loadWords(params?: string | SchoolbookFilters, clean: boolean = false, cb: () => void = () => {}) {
        if (typeof params == "string")
            this.loadWordsUser(params, cb);
        else {
            // clean && this.clearWords();
            clean && (() => {
                this.eof = false;
                this.loading = false;
                this.page = 0;
            })();
            this.loadWordsOwner(params, cb);
        }
    }

    private loadWordsOwner(params: SchoolbookFilters = schoolbookFiltersDefault, cb: () => void = () => { }) {
        if (this.eof || this.loading)
            return;
        this.loading = true;
        let content = { "page": this.page, ...params };
        http().postJson("/schoolbook/list", content).done((words) => {
            this.page === 0 && this.clearWords();
            if (words.length == 0) {
                this.eof = true;
            } else {
                words.forEach((word) => {
                    this.words.push(new OwnerWord(word));
                })
            }
            this.loading = false;
            this.page++;
            cb();
        }).error(() => {
            cb();
        })
    }

    private loadWordsUser(studentId: string, cb: () => void = () => { }) {
        if (this.eof || this.loading)
            return;
        this.loading = true;
        http().get("/schoolbook/list/" + this.page + "/" + studentId).done((words) => {
            this.page === 0 && this.clearWords();
            if (words.length == 0) {
                this.eof = true;
            } else {
                words.forEach((word) => {
                    this.words.push(new UserWord(word));
                });
            }
            this.loading = false;
            this.page++;
            cb();
        }).error(() => {
            cb();
        })
    }
}

export let schoolBook: SchoolBook = new SchoolBook();
