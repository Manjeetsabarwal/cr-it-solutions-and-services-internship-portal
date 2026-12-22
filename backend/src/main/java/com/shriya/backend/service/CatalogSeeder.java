package com.shriya.backend.service;

import com.shriya.backend.entity.AcademicCollege;
import com.shriya.backend.entity.AcademicUniversity;
import com.shriya.backend.entity.InternshipProgram;
import com.shriya.backend.repository.AcademicCollegeRepository;
import com.shriya.backend.repository.AcademicUniversityRepository;
import com.shriya.backend.repository.InternshipProgramRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class CatalogSeeder implements CommandLineRunner {
    private final InternshipProgramRepository programs;
    private final AcademicUniversityRepository universities;
    private final AcademicCollegeRepository colleges;

    @Override
    public void run(String... args) {
        List<InternshipProgram> seedPrograms = List.of(
                program("CRIT-ARED", "CR IT Solutions and Services", "Agriculture & Rural Enterprise Development", "Agricultural entrepreneurship, FPOs, market linkages and rural enterprise development."),
                program("CRIT-BMES", "CR IT Solutions and Services", "Business Management & Entrepreneurial Studies", "Business development, market research, MSME operations and startup planning."),
                program("CRIT-SIM", "CR IT Solutions and Services", "Social Sector & Institutional Management", "NGO management, development projects and institutional documentation."),
                program("CRIT-FARP", "CR IT Solutions and Services", "Financial Accounting & Regulatory Practices", "Bookkeeping, taxation awareness, financial records and compliance."),
                program("CRIT-BPPM", "CR IT Solutions and Services", "Business Operations & People Management", "Office administration, HR coordination and professional workplace skills."),
                program("CRIT-DSAET", "CR IT Solutions and Services", "Digital Solutions, AI & Emerging Technologies", "Digital marketing, AI applications, website solutions and emerging technologies."),
                program("CRIT-CESD", "CR IT Solutions and Services", "Community Engagement & Social Development", "Community outreach, social initiatives, civic participation and inclusive development."),
                program("CRIT-CWRE", "CR IT Solutions and Services", "Communication, Workplace Readiness & Employability", "Professional communication, workplace etiquette, career readiness and employability skills."),
                program("CRIT-CGDW", "CR IT Solutions and Services", "Child Growth, Development & Well-being", "Child development, learning support, safety, health and overall well-being."),
                program("CRIT-TPLT", "CR IT Solutions and Services", "Teaching Practices, Learning Technology & Training", "Teaching methods, instructional design, learning technology and training delivery."),
                program("CRIT-ESRL", "CR IT Solutions and Services", "Environmental Sustainability & Rural Livelihood Development", "Environmental awareness, sustainable practices and rural livelihood opportunities.")
        );
        java.util.Set<String> activeCodes = seedPrograms.stream().map(InternshipProgram::getCode).collect(java.util.stream.Collectors.toSet());
        programs.findAll().forEach(existing -> {
            if (!activeCodes.contains(existing.getCode()) && Boolean.TRUE.equals(existing.getActive())) {
                existing.setActive(false);
                programs.save(existing);
            }
        });
        seedPrograms.forEach(seed -> programs.findByCode(seed.getCode()).ifPresentOrElse(existing -> {
            existing.setProvider(seed.getProvider());
            existing.setTitle(seed.getTitle());
            existing.setDescription(seed.getDescription());
            existing.setActive(true);
            programs.save(existing);
        }, () -> programs.save(seed)));

        AcademicUniversity lnmu = universities.findByNameIgnoreCase("Lalit Narayan Mithila University")
                .orElseGet(() -> universities.save(AcademicUniversity.builder().name("Lalit Narayan Mithila University").active(true).build()));
        List.of("C.M. College, Darbhanga", "M.K. College, Laheriasarai", "University Department, LNMU")
                .forEach(name -> colleges.findByNameIgnoreCaseAndUniversityNameIgnoreCase(name, lnmu.getName())
                        .ifPresent(college -> {
                            college.setActive(false);
                            colleges.save(college);
                        }));
        List<String> lnmuColleges = List.of(
                "A. N. D. College, Shahpur Patory, Samastipur",
                "A. P. S. M. College, Barauni, Begusarai",
                "A.H.S.A. College, Madhubani",
                "A.M.M. College, Benipur, Darbhanga",
                "B. M. A. College, Baheri, Darbhanga",
                "B. M. College, Rahika, Madhubani",
                "B. R. B. College, Samastipur",
                "Baba Vishwanath Kedarnath Vimala College, Rampur Dudhpura, Samastipur",
                "Bahera College, Bahera, Darbhanga",
                "Basudev Ram Kishor Choudhary College, Jitwarpur Kumhira, Mushrigharari, Samastipur",
                "Bhardwaj College, Sakarpura, Hasanpur Road, Samastipur",
                "C. M. B. College, Deorh, Ghoghardiha, Madhubani",
                "C. M. College, Darbhanga",
                "C. M. J. College, Downwarihat, Madhubani",
                "C. M. Law College, Darbhanga",
                "C. M. Science College, Darbhanga",
                "Chhattu Roy College, Kishanpur, Samastipur",
                "D. B. College, Jaynagar, Madhubani",
                "D. B. K. N. College, Narhan, Samastipur",
                "D.N.Y. College, Madhubani",
                "Dr. L. K. V. D. College, Tajpur, Samastipur",
                "G. D. College, Begusarai",
                "G. M. R. D. College, Mohanpur, Samastipur",
                "G.K.P.D. College, Karpoorigram, Samastipur",
                "H. P. S. College, Madhepur, Madhubani",
                "Hari Anand College, Akaur, Benipatti, Madhubani",
                "J. K. College, Biraul, Darbhanga",
                "J. M. D. P. L. Mahila College, Madhubani",
                "J. N. College, Madhubani",
                "J. N. College, Nehra, Darbhanga",
                "Janaki Devi Gaurishankar Saraf Degree Mahila College, Jaynagar, Madhubani",
                "Janta Degree College, Korthu, Darbhanga",
                "K. S. College, Laheriasarai, Darbhanga",
                "K. V. Sc. College, Ucchaith, Madhubani",
                "K.S.R. College, Sarairanjan, Samastipur",
                "L. N. J. College, Jhanjharpur, Madhubani",
                "L.C.S. College, Darbhanga",
                "Lutan Jha College, Nanaur, Madhubani",
                "M. K. College, Laheriasarai, Darbhanga",
                "M. K. S. College, Trimuhan Chandauna, Darbhanga",
                "M. L. S. College, Sarisabpahi, Madhubani",
                "M. L. S. M. College, Darbhanga",
                "M. R. M. College, Darbhanga",
                "M.G. College, Darbhanga",
                "M.M. College, Kadirabad, Darbhanga",
                "M.M.T.M. College, Darbhanga",
                "M.R.S.M. College, Anandpur, Darbhanga",
                "Mahanth Narayan Das College, Chandauli, Ujiyarpur, Samastipur",
                "Mahanth Ram Jiwan Das College, Vishnupur, Begusarai",
                "Marwari College, Darbhanga",
                "Millat College, Laheriasarai, Darbhanga",
                "N. Jha Mahila College, Laheriasarai, Darbhanga",
                "P.D.K.J. College, Andharatharhi, Madhubani",
                "P.L.M. College, Jhanjharpur, Madhubani",
                "Q.A. Degree College, Jale, Darbhanga",
                "R. B. College, Dalsinghsarai, Samastipur",
                "R. B. S. College, Andaur, Samastipur",
                "R. C. S. College, Manjhaul, Begusarai",
                "R. K. College, Madhubani",
                "R. N. A. R. College, Samastipur",
                "R. N. College, Pandaul, Madhubani",
                "R.B.J. College, Bela, Darbhanga",
                "R.B.S. College, Teyai, Begusarai",
                "R.C.S.S. College, Bihat, Begusarai",
                "R.K.A. Law College, Begusarai",
                "R.L.S.R.M.D. College, Shivajinagar, Samastipur",
                "R.N.J.D. College, Madhwarpur, Madhubani",
                "S. B. S. S. College, Begusarai",
                "S. K. M. College, Begusarai",
                "S.K. College, Thatiya, Rosera, Samastipur",
                "S.M.J. College, Khajedih, Madhubani",
                "S.M.R.C.K. College, Samastipur",
                "S.N.M. College, Bhairaw Sthan, Madhubani",
                "Samastipur College, Samastipur",
                "Sant Kabir College, Samastipur",
                "Sati-Bharat College, Parari, Darbhanga",
                "Subdivision Govt. Degree College, Benipur, Darbhanga",
                "Triveni College, Chamtha, Begusarai",
                "U. P. College, Pusa, Samastipur",
                "U. R. College, Rosera, Samastipur",
                "V. S. J. College, Rajnagar, Madhubani",
                "Vidhi Mahavidyalay, Samastipur",
                "Women's College, Samastipur"
        );
        lnmuColleges.forEach(name -> colleges.findByNameIgnoreCaseAndUniversityNameIgnoreCase(name, lnmu.getName())
                .orElseGet(() -> colleges.save(AcademicCollege.builder().name(name).universityName(lnmu.getName()).active(true).build())));
    }

    private InternshipProgram program(String code, String provider, String title, String description) {
        return InternshipProgram.builder().code(code).provider(provider).title(title).description(description).active(true).createdAt(LocalDateTime.now()).build();
    }
}
