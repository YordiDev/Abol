package com.abol.fxml.student;

import com.abol.model.Internship;

import java.util.List;

public final class StudentSavedInternshipsController {

    private  SavedInternshipsPage savedInternshipsPage;

    StudentSavedInternshipsController(StudentDashboardContext context) {
        this.savedInternshipsPage = new SavedInternshipsPage(context);
    }

    void show() {
        savedInternshipsPage.show();
    }

    private static final class SavedInternshipsPage
            extends StudentBrowseInternshipsController.FilterableInternshipPage {

        SavedInternshipsPage(StudentDashboardContext context) {
            super(context);
        }

        @Override
        protected String getPageTitle() {
            return "Saved Internships";
        }

        @Override
        protected String getPageSubtitle() {
            return "Internships you have bookmarked for later review.";
        }

        @Override
        protected String getSearchPrompt() {
            return "Search saved internships by title, organization, or skill...";
        }

        @Override
        protected String getEmptyTitle() {
            return hasActiveCriteria()
                    ? "No Matching Saved Internships"
                    : "No Saved Internships Yet";
        }

        @Override
        protected String getEmptyDescription() {
            return hasActiveCriteria()
                    ? "Try adjusting your search keywords or clearing your active filters."
                    : "Bookmark internships while browsing to keep them saved here.";
        }

        @Override
        protected List<Internship> loadInternships() {
            String email = context.currentStudent == null
                    ? ""
                    : context.currentStudent.getEmail();
            return StudentBrowseInternshipsController.loadSavedInternships(email);
        }

        @Override
        protected void onAfterSaveToggled() {
            refreshCards();
        }
    }
}
