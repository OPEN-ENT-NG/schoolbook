import { notify, template, ng, http, navigationGuardService } from 'entcore';
import { schoolBook, NewWord, VisibleGroupUser, Report, SchoolBookFilter, GroupOrUser } from './model';
import { moment } from 'entcore';

export let schoolBookController = ng.controller('SchoolBookController', [
	'$scope', 'route', 'model', '$location',
	function ($scope, route, model, $location) {
		$scope.filters = SchoolBookFilter;
		$scope.filter = SchoolBookFilter.Any;
		$scope.words = schoolBook.words;
		$scope.words.slidedIndex = 0;
		$scope.userId = model.me.userId;
		$scope.resending = false;
		template.open('main', 'word-list');
		template.open('userView', '');

		$scope.updateFilter = function (filter: SchoolBookFilter) {
			schoolBook.loadWords({ filter }, $scope.filter != filter, () => {
				$scope.filter = filter;
				$scope.$apply();
			});
		}

		$scope.isCurrentFilter = function (filter: SchoolBookFilter) {
			return $scope.filter == filter;
		}

		$scope.resendWord = function () {
			if ($scope.resending) {
				return;
			}
			$scope.resending = true;
			http().post('schoolbook/word/resend/' + $scope.report.word.id).done((data) => {
				notify.info('schoolbook.resend.success');
				$scope.resending = false;
			}).error(e => {
				notify.info('schoolbook.resend.failed');
				$scope.resending = false;
			})
		}

		$scope.canInitNewWord = function() {
			return model.me.type!="PERSRELELEVE" && model.me.type!="ELEVE" && template.contains('userView', 'word-list-owner');
		}

		$scope.loadTemplate = function (selectedWordId) {
			if (selectedWordId) {
				$scope.words.one("change", () => {
					let founded = $scope.words.findIndex(word => word.id == selectedWordId);
					founded = Math.max(founded, 0);
					(founded > 0) && $scope.slidedWord(founded)
					$scope.$apply();
				});
			}
			if (model.me.type == "PERSRELELEVE") {
				getChildren();
				template.open('userView', 'word-list-parent');
			} else if (model.me.type == "ELEVE") {
				$scope.loadWords($scope.userId);
				template.open('userView', 'word-list-student');
			} else {
				$scope.loadWords();
				template.open('userView', 'word-list-owner');
			}
		};

		route({
			viewReport: function (params) {
				$scope.report = new Report(params.wordId, function () {
					template.open('userView', 'word-report');
					window.scrollTo(0, 0);
				}, function () { $scope.redirect('/list') });
			},
			viewList: function (params) {
				$scope.loadTemplate(params.wordId);
			},
			viewPrint: function (params) {
				$scope.redirect('/list');
			}
		});

		$scope.slidedWord = function (index) {
			if ($scope.words.slidedIndex != index)
				$scope.words.slidedIndex = index;
			else
				$scope.words.slidedIndex = undefined;
		}

		$scope.redirect = function (path) {
			if ($location.path() != path)
				$location.path(path);
			else
				location.reload();
		}

		let getChildren = function () {
			http().get('directory/user/' + model.me.userId).done((data) => {
				$scope.children = data.children;
				$scope.selectChild($scope.children[0]);
			})
		};

		$scope.selectChild = function (child) {
			$scope.selectedChild = child;
			schoolBook.clearWords();
			schoolBook.loadWords($scope.selectedChild.id);
			$scope.words.slidedIndex = 0;
		}

		$scope.loadWords = function (id?: string) {
			schoolBook.loadWords(id);
		};

		$scope.openCloseContent = function (element) {
			if (element.slided)
				element.slided = false;
			else
				element.slided = true;
		};

		$scope.getRepliesForWordNum = function( idx ){
			if( $scope.words.length() > idx
				  && ! $scope.words.all[idx].responses.isEmpty() ) {
				return $scope.words.all[idx].responses.all.map( 
					(reply, num) => { return "word-reply-id-"+ idx +"-"+ num }
				).reduce(
					(accum, rep) => { return ""+accum+rep+" " }
				);
			} else {
				return '';
			}
		}

		$scope.initNewWord = function () {
			$scope.visibleGroupUser = new VisibleGroupUser();
			$scope.newWord = new NewWord();
			template.open('userView', 'new-word');
		};

		$scope.selector = {
			search: '',
			selectedGroup: false,
			loading: false
		};

		$scope.selectGroupOrUserItem = async function (selected: GroupOrUser) {
			$scope.selector.loading = true;
			await $scope.newWord.selectGroupOrUserItem(selected);
			$scope.selector.loading = false;
			$scope.$apply();
		}

		$scope.saveNewWord = async function () {
			$scope.words.slidedIndex = 0;
			const ok = await $scope.newWord.create();
			if (ok) {
				navigationGuardService.resetAll();
				template.open('userView', 'word-list-owner');
				schoolBook.clearWords();
				notify.info('schoolbook.notify.saved');
				$scope.loadWords();
			} else {
				template.open('userView', 'new-word');
			}
		};

		$scope.correctWord = async function (word) {
			const bool = await word.save();
			if (bool) {
				notify.info('schoolbook.notify.modified');
				word.wordEditing = false;
				word.slided = true;
				$scope.$apply();
			}
		}

		$scope.removeWord = function (word) {
			word.remove().then((bool) => {
				if (bool) {
					notify.info('schoolbook.notify.deleted');
					word.wordEditing = false;
					word.slided = true;
					$scope.$apply();
					word.showConfirmRemove = false;
					$scope.words.remove(word);
				}
			});
		}


		$scope.editResponse = function (word, comment) {
			word.editResp(comment).then((bool) => {
				if (bool)
					$scope.$apply();
			});
		}

		$scope.ackFilter = function (ack) {
			return function (report) {
				return ack ?
					report.acknowledgments.length() > 0 :
					report.acknowledgments.length() <= 0
			}
		}

		$scope.respFilter = function (report) {
			return report.responses.length() > 0;
		}

		$scope.cancelNewWord = function () {
			navigationGuardService.resetAll();
			this.newWord = new NewWord();
			template.open('userView', 'word-list-owner');
		};

        $scope.normalizeDateToUtc = function(date: string) {
            if(date.lastIndexOf('+') !== -1 || date.toLowerCase().lastIndexOf('z') !== -1) {
                return date;
            }
            return date + 'Z';
        };

		$scope.formatDate = function (date) {
			return moment($scope.normalizeDateToUtc(date)).local().format('dddd LL');
		};

		$scope.formatDateL = function (date) {
			return moment($scope.normalizeDateToUtc(date)).local().format('L');
		};

		$scope.formatDateDD = function (date) {
			return moment($scope.normalizeDateToUtc(date)).local().format('DD');
		};
	}
]);
