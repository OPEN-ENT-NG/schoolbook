import { notify, idiom as lang, template, routes, model, ng } from 'entcore/entcore';
import { schoolBook, Word, NewWord, VisibleGroupUser, Report } from './model';
import { $ } from "entcore/libs/jquery/jquery";
import { moment } from 'entcore/libs/moment/moment';
import { _ } from 'entcore/libs/underscore/underscore';

export let schoolBookController = ng.controller('SchoolBookController', [
	'$scope', 'route', 'model',
	function ($scope, route, model) {

		$scope.words = schoolBook.words;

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

		let getChildren = function(){
			http().get('directory/user/'+model.me.userId).done((data) => {
				$scope.children = data.children;
				$scope.selectChild = $scope.children[0];
				schoolBook.loadWordsUser($scope.selectChild.id);

			})
		};

		$scope.loadWordsRelative = function(){
			schoolBook.loadWordsUser($scope.selectChild.id);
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

		$scope.initReport = function(id) {
			$scope.report = new Report(id);
			console.log($scope.report);
		}

		$scope.previousStep= function(){
			if($scope.step > 1)
				$scope.step--;
		};

		$scope.nextStep = function(){
			if($scope.step < 4)
				$scope.step++;
		};

		$scope.cancelNewWord = function(){
			this.newWord = new NewWord();
			template.open('userView', 'word-list-owner');
		};

		$scope.formatDate = function(date){
			return moment(date).utc().local().format('dddd LL');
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

