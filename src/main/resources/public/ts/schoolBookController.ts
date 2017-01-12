import { notify, idiom as lang, template, routes, model, ng } from 'entcore/entcore';
import { schoolBook, Word, NewWord, VisibleGroupUser } from './model';
import { $ } from "entcore/libs/jquery/jquery";
import { moment } from 'entcore/libs/moment/moment';
import { _ } from 'entcore/libs/underscore/underscore';

export let schoolBookController = ng.controller('SchoolBookController', [
	'$scope', 'route', 'model',
	function ($scope, route, model) {

		$scope.words = schoolBook.words;
		$scope.page=0;
		$scope.visibleGroupUser;
		$scope.selectedUsers = [];
		$scope.selectedGroups = [];

		template.open('main', 'word-list');
		template.open('userView', '');

		$scope.loadTemplate = function(){
			if(model.me.profiles[0] === "Relative"){
				$scope.getChildren();
				template.open('userView', 'word-list-parent');
			}else if(model.me.profiles[0]  === "Student"){
				$scope.loadWordsStudent();
				template.open('userView', 'word-list-student');
			}else{
				$scope.loadWordsOwner();
				template.open('userView', 'word-list-owner');
			}
		}

		$scope.getChildren = function(){
			http().get('directory/user/'+model.me.userId).done((data) => {
				$scope.children = data.children;
				$scope.selectChild = $scope.children[0];
				schoolBook.loadWordsUser($scope.page++, $scope.selectChild.id);

			})
		}

		$scope.loadWordsRelative = function(){
			schoolBook.loadWordsUser($scope.page++, $scope.selectChild.id);

		}

		$scope.loadWordsOwner = function(){
			schoolBook.loadWordsOwner({"page" : $scope.page++});
		};

		$scope.loadWordsStudent = function(){
			schoolBook.loadWordsUser($scope.page++, model.me.userId);
		};

		$scope.openCloseContent= function(element){
			if(element.slided)
				element.slided=false;
			else
				element.slided=true;
		}
		
		$scope.newWord = function(){
			$scope.visibleGroupUser = new VisibleGroupUser();
			$scope.word = {}
			template.open('userView', 'new-word');
		}

		$scope.saveNewWord = function(word){
			
			word.userList = cleanGroupOrUser($scope.selectedUsers);
			word.groupList = cleanGroupOrUser($scope.selectedGroups);

			template.open('userView', 'word-list-owner');
			new NewWord(word).save().then(function(ok){
				if(ok){
					schoolBook.clearWords();
					$scope.page=0;
					notify.info('schoolbook.notify.saved');
					$scope.loadWordsOwner();
				}else{
					template.open('userView', 'new-word');
				}
			})
		}

		$scope.countStudents = function(word){
			let content= {
				groupIds: [],
				userIds: []
			};
			$scope.selectedGroups.forEach((group) => {
				content.groupIds.push(group.id);
			})
			$scope.selectedUsers.forEach((user) => {
				content.userIds.push(user.id);
			})
			http().postJson('/schoolbook/students/visibles/count', content).done((data) => {
				word.count = data.countUser;
			})
		}

		var cleanGroupOrUser = function(list) {
			_.forEach(list, function(item) {
				delete item.type;
			});
			return list;
		}

		$scope.previousStep= function(){
			if($scope.step > 1)
				$scope.step--;
		}

		$scope.nextStep = function(){
			if($scope.step < 4)
				$scope.step++;
		}

		$scope.cancelNewWord = function(){
			template.open('userView', 'word-list-owner');
		}

		$scope.formatDate = function(date){
			return moment(date).utc().local().format('dddd LL');
		};

		$scope.selectGroupOrUserItem = function (selectedItem) {
			if (selectedItem.type == 'group') {
				$scope.selectedGroups.push(selectedItem);
			} else {
				$scope.selectedUsers.push(selectedItem);
			}
		};

		$scope.removeGroupOrUserItem = function (selectedItem) {
			if (selectedItem.type == 'group') {
				var index = $scope.selectedGroups.indexOf(selectedItem);
				if (index !== -1) {
					$scope.selectedGroups.splice(index, 1);
				}
			} else {
				var index = $scope.selectedUsers.indexOf(selectedItem);
				if (index !== -1) {
					$scope.selectedUsers.splice(index, 1);
				}
			}
		};

		if(model.me.profiles) {
			$scope.loadTemplate();
		} else {
			http().bind("request-ended.refreshAvatar", function() {
				$scope.loadTemplate();
			});
		}
	}
]);

