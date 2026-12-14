package com.awd.job.service;

import com.awd.job.dto.JobRequest;
import com.awd.job.dto.JobResponse;
import com.awd.job.entity.Job;
import com.awd.job.exception.ResourceNotFoundException;
import com.awd.job.mapper.JobMapper;
import com.awd.job.producer.JobProducer;   // NOUVEAU (1) : import du producteur RabbitMQ
import com.awd.job.repository.JobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class JobService {

    private final JobRepository jobRepository;
    private final CategoryService categoryService;
    private final JobProducer jobProducer;  // NOUVEAU (2) : champ du producteur

    // NOUVEAU (2) : JobProducer ajouté au constructeur existant
    public JobService(JobRepository jobRepository, CategoryService categoryService, JobProducer jobProducer) {
        this.jobRepository = jobRepository;
        this.categoryService = categoryService;
        this.jobProducer = jobProducer;
    }

    /** Lists jobs, optionally filtered by availability and/or category. */
    @Transactional(readOnly = true)
    public List<JobResponse> search(Boolean available, Long categoryId) {
        if (categoryId != null) {
            categoryService.getCategory(categoryId); // 404 if the category does not exist
        }
        return jobRepository.search(available, categoryId).stream().map(JobMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public JobResponse findById(Long id) {
        return JobMapper.toResponse(getJob(id));
    }

    // NOUVEAU (3) : corps de create() complété avec la publication RabbitMQ
    public JobResponse create(JobRequest request) {
        // 1. Création de l'entité
        Job job = new Job();

        // 2. Mapping et association à la catégorie existante
        JobMapper.updateEntity(job, request, categoryService.getCategory(request.categoryId()));

        // 3. Sauvegarde en MySQL
        Job savedJob = jobRepository.save(job);

        // 4. Construction d'un message simple
        String message = "Nouvelle offre disponible : " + savedJob.getName();

        // 5. Publication asynchrone dans RabbitMQ
        jobProducer.envoyerNotification(message);

        // 6. Réponse REST habituelle
        return JobMapper.toResponse(savedJob);
    }

    public JobResponse update(Long id, JobRequest request) {
        Job job = getJob(id);
        JobMapper.updateEntity(job, request, categoryService.getCategory(request.categoryId()));
        return JobMapper.toResponse(job);
    }

    /** Opens or closes a job without sending the whole object. */
    public JobResponse setAvailability(Long id, boolean available) {
        Job job = getJob(id);
        job.setAvailable(available);
        return JobMapper.toResponse(job);
    }

    public void delete(Long id) {
        jobRepository.delete(getJob(id));
    }

    private Job getJob(Long id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job", id));
    }
}