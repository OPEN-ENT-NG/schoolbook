import { notify, idiom as lang, template, routes, model, ng } from 'entcore/entcore';
import { schoolBook, Word, NewWord, VisibleGroupUser, Report } from './model';
import { $ } from "entcore/libs/jquery/jquery";
import { moment } from 'entcore/libs/moment/moment';
import { _ } from 'entcore/libs/underscore/underscore';

export let schoolBookController = ng.controller('SchoolBookController', [
	'$scope', 'route', 'model', '$location',
	function ($scope, route, model, $location) {

		$scope.words = schoolBook.words;
		$scope.userId = model.me.userId;
		template.open('main', 'word-list');
		template.open('userView', '');

		$scope.loadTemplate = function(){
			if(model.me.profiles[0] === "Relative"){
				getChildren();
				template.open('userView', 'word-list-parent');
			}else if(model.me.profiles[0]  === "Student"){
				$scope.loadWordsStudent();
				template.open('userView', 'word-list-student');
			}else{
				$scope.loadWordsOwner();
				template.open('userView', 'word-list-owner');
			}
		};

		route({
			viewReport: function (params) {
				$scope.report = new Report(params.wordId, function(){
					template.open('userView', 'word-report');
				}, function(){ $scope.redirect('/list')});
			},
			viewList: function (params) {
				if(model.me.profiles) {
					$scope.loadTemplate();
				} else {
					http().bind("request-ended.refreshAvatar", function() {
						$scope.loadTemplate();
					});
				}
			},
			viewPrint: function(params){
				$scope.redirect('/list');
			}
		});

		$scope.redirect= function(path){
			$location.path(path);
		}

		let getChildren = function(){
			http().get('directory/user/'+model.me.userId).done((data) => {
				$scope.children = data.children;
				$scope.selectChild($scope.children[0]);
			})
		};

		$scope.selectChild= function(child){
			$scope.selectedChild = child;
			schoolBook.clearWords();
			schoolBook.loadWordsUser($scope.selectedChild.id);
		}

		$scope.loadWordsRelative = function(){
			schoolBook.loadWordsUser($scope.selectedChild.id);
		};

		$scope.loadWordsOwner = function(){
			schoolBook.loadWordsOwner();
		};

		$scope.loadWordsStudent = function(){
			schoolBook.loadWordsUser(model.me.userId);
		};

		$scope.openCloseContent= function(element){
			if(element.slided)
				element.slided=false;
			else
				element.slided=true;
		};
		
		$scope.initNewWord = function(){
			$scope.visibleGroupUser = new VisibleGroupUser();
			$scope.newWord = new NewWord();
			template.open('userView', 'new-word');
		};

		$scope.saveNewWord = function(){			
			template.open('userView', 'word-list-owner');
			$scope.newWord.create().then(function(ok){
				if(ok){
					schoolBook.clearWords();					
					notify.info('schoolbook.notify.saved');
					$scope.loadWordsOwner();
				}else{
					template.open('userView', 'new-word');
				}
			})
		};

		$scope.correctWord = function(word){
			word.save().then((bool) => {
				if(bool){
					notify.info('schoolbook.notify.modified');
					word.wordEditing=false;
					word.slided=true;
					$scope.$apply();
				}
			});
		}

		$scope.removeWord = function(word){
			word.remove().then((bool) => {
				if(bool){
					notify.info('schoolbook.notify.deleted');
					word.wordEditing=false;
					word.slided=true;
					$scope.$apply();
					word.showConfirmRemove = false;
					$scope.words.remove(word);
				}
			});
		}


		$scope.createEditResponse= function(word, action){
			if(action === 'save')
				word.saveResp(word.userResponse, $scope.selectedChild.id);
			if(action === 'edit')
				word.editResp(word.userResponse);
		}

		$scope.ackFilter = function(ack){
			return function(report) {
				return ack ? 
				report.acknowledgments.length() > 0 : 
				report.acknowledgments.length() <= 0
			}
		}

		$scope.respFilter = function(report){
			return report.responses.length() > 0 ;
		}

		$scope.cancelNewWord = function(){
			this.newWord = new NewWord();
			template.open('userView', 'word-list-owner');
		};

		$scope.formatDate = function(date){
			return moment(date).utc().local().format('dddd LL');
		};

	}
]);

