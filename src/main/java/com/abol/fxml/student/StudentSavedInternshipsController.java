package com.abol.fxml.student;

import com.abol.model.Internship;

import java.util.List;

// Saved Internships page: inherits rendering, pagination, and live unsave sync
// from StudentBrowseInternshipsController.StudentInternshipPage.
public final class StudentSavedInternshipsController {

    private  SavedInternshipsPage savedInternshipsPage;

    /**
     * Public no-arg constructor for Scene Builder and FXMLLoader.
     */
    public StudentSavedInternshipsController() {
    }

    StudentSavedInternshipsController(StudentDashboardContext context) {
        this.savedInternshipsPage = new SavedInternshipsPage(context);
    }

    void show() {
        savedInternshipsPage.show();
    }

    private static final class SavedInternshipsPage
            extends StudentBrowseInternshipsController.StudentInternshipPage {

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
        protected String getEmptyTitle() {
            return "No Saved Internships Yet";
        }

        @Override
        protected String getEmptyDescription() {
            return "Bookmark internships while browsing to keep them saved here.";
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
            // Immediately remove unsaved internships from the page.
            refreshCards();
        }
    }
}
