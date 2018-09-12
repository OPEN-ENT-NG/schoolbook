import { notify, idiom as lang, template, routes, model, ng } from 'entcore';
import { schoolBook, Word, NewWord, VisibleGroupUser, Report, GroupOrUser } from './model';
import { moment } from 'entcore';

export let schoolBookController = ng.controller('SchoolBookController', [
	'$scope', 'route', 'model', '$location',
	function ($scope, route, model, $location) {

		$scope.words = schoolBook.words;
		$scope.words.slidedIndex=0;
		$scope.userId = model.me.userId;
		template.open('main', 'word-list');
		template.open('userView', '');

		$scope.loadTemplate = function(){
			if(model.me.type == "PERSRELELEVE"){
				getChildren();
				template.open('userView', 'word-list-parent');
			}else if(model.me.type == "ELEVE"){
				$scope.loadWords($scope.userId);
				template.open('userView', 'word-list-student');
			}else{
				$scope.loadWords();
				template.open('userView', 'word-list-owner');
			}
		};

		route({
			viewReport: function (params) {
				$scope.report = new Report(params.wordId, function(){
					template.open('userView', 'word-report');
					window.scrollTo(0,0);
				}, function(){ $scope.redirect('/list')});
			},
			viewList: function (params) {
				$scope.loadTemplate();
			},
			viewPrint: function(params){
				$scope.redirect('/list');
			}
		});

		$scope.slidedWord= function(index){
			if($scope.words.slidedIndex != index)
				$scope.words.slidedIndex=index;
			else
				$scope.words.slidedIndex=undefined;
		}

		$scope.redirect= function(path){
			if($location.path() != path)
				$location.path(path);
			else
				location.reload();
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
			schoolBook.loadWords($scope.selectedChild.id);
			$scope.words.slidedIndex=0;
		}

		$scope.loadWords = function(id?: string){
			schoolBook.loadWords(id);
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
		
		$scope.selector = {
			search: '',
			selectedGroup: false,
			loading: false
		};

		$scope.selectGroupOrUserItem = async function(selected:GroupOrUser) {
			$scope.selector.loading = true;
			await $scope.newWord.selectGroupOrUserItem(selected);
			$scope.selector.loading = false;
			$scope.$apply();
		}

		$scope.saveNewWord = function(){
			template.open('userView', 'word-list-owner');
			$scope.words.slidedIndex=0;
			$scope.newWord.create().then(function(ok){
				if(ok){
					schoolBook.clearWords();
					notify.info('schoolbook.notify.saved');
					$scope.loadWords();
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


		$scope.editResponse= function(word, comment){
			word.editResp(comment).then((bool) => {
				if(bool)
					$scope.$apply();
			});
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
			return moment.utc(date).local().format('dddd LL');
		};
		$scope.formatDateL= function(date){
			return moment.utc(date).local().format('L');
		};
		$scope.formatDateDD= function(date){
			return moment.utc(date).local().format('DD');
		};
	}
	]);
