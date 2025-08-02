package com.example.bontran.accounts.service.implement;

import com.example.bontran.accounts.constants.AccountsConstants;
import com.example.bontran.accounts.dto.AccountsDto;
import com.example.bontran.accounts.dto.CustomerDto;
import com.example.bontran.accounts.entity.Accounts;
import com.example.bontran.accounts.entity.Customer;
import com.example.bontran.accounts.exception.CustomerAlreadyExistsException;
import com.example.bontran.accounts.exception.ResourceNotFoundException;
import com.example.bontran.accounts.mapper.AccountsMapper;
import com.example.bontran.accounts.mapper.CustomerMapper;
import com.example.bontran.accounts.repository.AccountsRepository;
import com.example.bontran.accounts.repository.CustomerRepository;
import com.example.bontran.accounts.service.IAccountService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Random;

@Service
@AllArgsConstructor
public class AccountService implements IAccountService {
    private AccountsRepository accountsRepository;
    private CustomerRepository customerRepository;

    @Override
    public void createAccount(CustomerDto customerDto) {
        Customer customer = CustomerMapper.MapToCustomer(customerDto, new Customer());
        Optional<Customer> optionalCustomer = customerRepository.findByMobileNumber(customer.getMobileNumber());
        if(optionalCustomer.isPresent()) {
            throw new CustomerAlreadyExistsException("Customer already registered with given mobile number " + customerDto.getMobileNumber());
        }
        customer.setCreatedAt(LocalDateTime.now());
        customer.setCreatedBy("BonTran");
        Customer saveCustomer = customerRepository.save(customer);
        accountsRepository.save(createNewAccount(saveCustomer));
    }

    @Override
    public CustomerDto fetchAccount(String mobileNumber) {
        Customer customer = customerRepository.findByMobileNumber(mobileNumber)
                .orElseThrow(
                        () -> new ResourceNotFoundException("Customer", "mobileNumber", mobileNumber)
                );
        Accounts accounts = accountsRepository.findByCustomerId(customer.getCustomerId())
                .orElseThrow(
                        () -> new ResourceNotFoundException("Account", "customerIdr", customer.getCustomerId().toString())
                );

        CustomerDto customerDto = CustomerMapper.MapToCustomerDto(customer, new CustomerDto());
        customerDto.setAccountsDto(AccountsMapper.mapToAccountsDto(accounts, new AccountsDto()));
        return customerDto;
    }

    @Override
    public boolean updateAccount(CustomerDto customerDto) {
        AccountsDto accountsDto = customerDto.getAccountsDto();
        if(accountsDto == null) return false;
        Accounts accounts = accountsRepository.findById(accountsDto.getAccountNumber()).orElseThrow(
                ()-> new ResourceNotFoundException("Account", "AccountNumber", accountsDto.getAccountNumber().toString())
        );
        AccountsMapper.mapToAccounts(customerDto.getAccountsDto(), accounts);
        accounts = accountsRepository.save(accounts);
        Long customerId = accounts.getCustomerId();
        Customer customer = customerRepository.findById(customerId).orElseThrow(
                ()-> new ResourceNotFoundException("Customer" , "CustomerId", customerId.toString())
        );
        CustomerMapper.MapToCustomer(customerDto, customer);
        //in spring java jpa if we do not find any primary key in object customer
        //it will simply do insert otherwise update
        customerRepository.save(customer);
        return true;
    }

    public Accounts createNewAccount(Customer customer) {
        Accounts newAccount = new Accounts();
        newAccount.setCustomerId(customer.getCustomerId());
        long radomAccountNumber = 1000000000L + new Random().nextInt(900000000);
        newAccount.setAccountNumber(radomAccountNumber);
        newAccount.setAccountType(AccountsConstants.SAVINGS);
        newAccount.setBranchAddress(AccountsConstants.ADDRESS);
        newAccount.setCreatedAt(LocalDateTime.now());
        newAccount .setCreatedBy("BonTran");
        return newAccount;
    }
}
